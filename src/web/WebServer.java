package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import main.Main;
import model.Document;
import model.Query;
import model.Result;
import service.DocumentLoader;
import service.GeminiService;
import service.InMemoryRetriever;
import service.ResponseDecider;
import service.Retriever;
import service.SemanticRetriever;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Embedded HTTP server exposing the ConfidenceKnowledgeRetriever multi-page web UI and JSON API.
 */
public class WebServer {

    public static final int DEFAULT_PORT = 8080;

    private final InMemoryRetriever jaccardRetriever;
    private final SemanticRetriever semanticRetriever;
    private final ResponseDecider decider;
    private final GeminiService geminiService;
    private final Path csvStoragePath;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private HttpServer server;
    private ExecutorService executor;

    public WebServer() {
        this(new GeminiService(), new SemanticRetriever(), Main.DEFAULT_CSV_PATH);
    }

    public WebServer(GeminiService geminiService) {
        this(geminiService, new SemanticRetriever("", SemanticRetriever.DEFAULT_EMBEDDING_MODEL), null);
    }

    public WebServer(GeminiService geminiService, SemanticRetriever semanticRetriever, Path csvStoragePath) {
        this.jaccardRetriever = new InMemoryRetriever();
        this.semanticRetriever = semanticRetriever;
        this.decider = new ResponseDecider();
        this.geminiService = geminiService;
        this.csvStoragePath = csvStoragePath;
        loadInitialDocuments();
    }

    private void loadInitialDocuments() {
        int loaded = 0;
        if (csvStoragePath != null) {
            try {
                loaded = DocumentLoader.loadFromCsv(csvStoragePath, jaccardRetriever);
            } catch (IOException ignored) {
                // Fall back to built-in samples.
            }
        }
        if (loaded == 0) {
            Main.loadSampleDocuments(jaccardRetriever);
        }
        jaccardRetriever.getAllDocuments().forEach(semanticRetriever::addDocument);
    }

    public static void main(String[] args) throws IOException {
        int port = parsePort(args);
        WebServer app = new WebServer();
        app.start(port);
        System.out.println("ConfidenceKnowledgeRetriever web server running at http://localhost:" + app.getPort());
        if (app.semanticRetriever.isSemanticAvailable()) {
            int cached = app.semanticRetriever.loadCachedEmbeddingsOnly();
            System.out.println("Loaded " + cached + "/" + app.jaccardRetriever.size()
                    + " cached embeddings; backfilling remaining in background...");
            app.semanticRetriever.preloadEmbeddingsAsync();
        }
    }

    private static int parsePort(String[] args) {
        if (args != null && args.length > 0) {
            try {
                return Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                // Fall back to default port.
            }
        }
        return DEFAULT_PORT;
    }

    /**
     * Starts the HTTP server on localhost using the requested port (or 0 for an ephemeral port).
     */
    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", this::handleHome);
        server.createContext("/how-it-works", this::handleHowItWorks);
        server.createContext("/scoring", this::handleScoring);
        server.createContext("/knowledge-base", this::handleKnowledgeBase);
        server.createContext("/api/ask", this::handleAsk);
        server.createContext("/api/documents", this::handleDocuments);
        executor = Executors.newFixedThreadPool(4);
        server.setExecutor(executor);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    public int getPort() {
        return server == null ? -1 : server.getAddress().getPort();
    }

    private void handleHome(HttpExchange exchange) throws IOException {
        if (!"/".equals(exchange.getRequestURI().getPath())) {
            sendHtml(exchange, 404, WebLayout.render("/", "Not Found",
                    "<h1>404 — Page Not Found</h1><p class=\"lead\">Return to <a href=\"/\" style=\"color:var(--accent);\">Ask &amp; Test</a>.</p>"));
            return;
        }
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        sendHtml(exchange, 200, WebPages.homePage(semanticRetriever.isSemanticAvailable()));
    }

    private void handleHowItWorks(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        sendHtml(exchange, 200, WebPages.howItWorksPage());
    }

    private void handleScoring(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        sendHtml(exchange, 200, WebPages.scoringPage());
    }

    private void handleKnowledgeBase(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        sendHtml(exchange, 200, WebPages.knowledgeBasePage());
    }

    private void handleAsk(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }

        String body = readBody(exchange);
        Map<String, String> payload = JsonUtil.parseFlatObject(body);
        String question = payload.get("question");
        String requestedMode = payload.get("mode");
        boolean allowFallback = "true".equalsIgnoreCase(payload.get("fallback"));

        boolean useSemantic = !"jaccard".equalsIgnoreCase(requestedMode) && semanticRetriever.isSemanticAvailable();
        String activeMode = useSemantic ? "semantic" : "jaccard";

        try {
            Query query = new Query(question);
            List<Result> results;
            String decision;

            if (useSemantic) {
                results = semanticRetriever.retrieve(query);
                decision = decider.decide(results);
            } else {
                lock.readLock().lock();
                try {
                    results = jaccardRetriever.retrieve(query);
                    decision = decider.decide(results);
                } finally {
                    lock.readLock().unlock();
                }
            }

            double topScore = results.isEmpty() ? 0.0 : results.get(0).getScore();
            String tier = resolveTier(topScore);
            GeminiService.GenerationResult aiResult = geminiService.generateAnswer(query, results, allowFallback);
            String json = buildAskSuccessJson(
                    activeMode, allowFallback, topScore, tier, decision, query.tokenize(), results, aiResult);
            sendJson(exchange, 200, json);
        } catch (EmptyQueryException | KnowledgeBaseEmptyException e) {
            String errorJson = String.format(Locale.ROOT,
                    "{\"error\":\"%s\",\"errorType\":\"%s\"}",
                    JsonUtil.escape(e.getMessage()),
                    JsonUtil.escape(e.getClass().getSimpleName()));
            sendJson(exchange, 400, errorJson);
        }
    }

    private void handleDocuments(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("GET".equals(method)) {
            List<Document> docs;
            lock.readLock().lock();
            try {
                docs = jaccardRetriever.getAllDocuments();
            } finally {
                lock.readLock().unlock();
            }
            sendJson(exchange, 200, buildDocumentsJson(docs));
            return;
        }

        if ("POST".equals(method)) {
            Map<String, String> payload = JsonUtil.parseFlatObject(readBody(exchange));
            String id = payload.get("id");
            String title = payload.get("title");
            String content = payload.get("content");
            String answer = payload.get("answer");

            if (isBlank(id) || isBlank(title) || isBlank(content) || isBlank(answer)) {
                sendJson(exchange, 400, "{\"error\":\"All fields (id, title, content, answer) are required.\"}");
                return;
            }

            Document doc = new Document(id.trim(), title.trim(), content.trim(), answer.trim());
            lock.writeLock().lock();
            try {
                jaccardRetriever.addDocument(doc);
                semanticRetriever.addDocument(doc);
                if (csvStoragePath != null) {
                    DocumentLoader.appendToCsv(csvStoragePath, doc);
                }
            } finally {
                lock.writeLock().unlock();
            }

            sendJson(exchange, 201, String.format(Locale.ROOT,
                    "{\"status\":\"added\",\"id\":\"%s\"}", JsonUtil.escape(doc.getId())));
            return;
        }

        sendMethodNotAllowed(exchange);
    }

    private String resolveTier(double score) {
        if (score >= ResponseDecider.HIGH_CONFIDENCE_THRESHOLD) {
            return "HIGH";
        }
        if (score >= ResponseDecider.LOW_CONFIDENCE_THRESHOLD) {
            return "LOW";
        }
        return "UNKNOWN";
    }

    private String buildAskSuccessJson(String mode, boolean fallbackEnabled, double topScore, String tier,
                                       String decision, List<String> tokens, List<Result> results,
                                       GeminiService.GenerationResult aiResult) {
        int limit = Math.min(8, results.size());
        StringBuilder resultsJson = new StringBuilder("[");
        for (int i = 0; i < limit; i++) {
            if (i > 0) {
                resultsJson.append(',');
            }
            Result r = results.get(i);
            resultsJson.append(String.format(Locale.ROOT,
                    "{\"id\":\"%s\",\"title\":\"%s\",\"score\":%.4f}",
                    JsonUtil.escape(r.getDocument().getId()),
                    JsonUtil.escape(r.getDocument().getTitle()),
                    r.getScore()));
        }
        resultsJson.append(']');

        return String.format(Locale.ROOT,
                "{\"retrieverMode\":\"%s\",\"fallbackEnabled\":\"%s\",\"score\":%.4f,\"tier\":\"%s\",\"decision\":\"%s\",\"aiStatus\":\"%s\",\"aiModel\":\"%s\",\"aiAnswer\":\"%s\",\"tokens\":%s,\"results\":%s}",
                JsonUtil.escape(mode),
                fallbackEnabled,
                topScore,
                tier,
                JsonUtil.escape(decision),
                JsonUtil.escape(aiResult.status()),
                JsonUtil.escape(aiResult.model()),
                JsonUtil.escape(aiResult.text()),
                JsonUtil.toJsonStringArray(tokens),
                resultsJson);
    }

    private String buildDocumentsJson(List<Document> docs) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < docs.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            Document d = docs.get(i);
            sb.append(String.format(Locale.ROOT,
                    "{\"id\":\"%s\",\"title\":\"%s\",\"content\":\"%s\",\"answer\":\"%s\"}",
                    JsonUtil.escape(d.getId()),
                    JsonUtil.escape(d.getTitle()),
                    JsonUtil.escape(d.getContent()),
                    JsonUtil.escape(d.getAnswer())));
        }
        sb.append(']');
        return sb.toString();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        sendBytes(exchange, status, "text/html; charset=UTF-8", html.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        sendBytes(exchange, status, "application/json; charset=UTF-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
    }

    private static void sendBytes(HttpExchange exchange, int status, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
