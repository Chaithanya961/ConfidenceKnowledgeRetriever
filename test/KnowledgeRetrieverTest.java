import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import main.Main;
import model.Document;
import model.Query;
import model.Result;
import service.DocumentLoader;
import service.EnvConfig;
import service.GeminiService;
import service.InMemoryRetriever;
import service.ResponseDecider;
import service.SemanticRetriever;
import web.JsonUtil;
import web.WebServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/**
 * Assertion-based unit and integration tests for ConfidenceKnowledgeRetriever.
 * Run with: java -ea -cp out KnowledgeRetrieverTest
 */
public class KnowledgeRetrieverTest {

    public static void main(String[] args) throws Exception {
        testEmptyKnowledgeBaseThrows();
        testEmptyAndInvalidQueriesThrow();
        testQueryTokenization();
        testJaccardSimilarityAndSorting();
        testFindByIdAndUpdate();
        testResponseDeciderBoundaries();
        testEndToEndThreeQueryTypes();
        testEnvConfigAndGeminiGuardrail();
        testDocumentLoaderAndSemanticMath();
        testWebServerRoutesAndApi();
        System.out.println("All KnowledgeRetrieverTest assertions passed.");
    }

    private static void testEmptyKnowledgeBaseThrows() throws EmptyQueryException {
        InMemoryRetriever emptyRetriever = new InMemoryRetriever();
        boolean threw = false;
        try {
            emptyRetriever.retrieve(new Query("What is JVM?"));
        } catch (KnowledgeBaseEmptyException e) {
            threw = true;
        }
        assert threw : "Expected KnowledgeBaseEmptyException when no documents are loaded.";
    }

    private static void testEmptyAndInvalidQueriesThrow() throws KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        Main.loadSampleDocuments(retriever);

        for (String badInput : new String[]{null, "", "   ", "?!.,---"}) {
            boolean threw = false;
            try {
                retriever.retrieve(badInput == null ? null : new Query(badInput));
            } catch (EmptyQueryException e) {
                threw = true;
            }
            assert threw : "Expected EmptyQueryException for input: " + badInput;
        }
    }

    private static void testQueryTokenization() {
        Query query = new Query("  What is JVM, in Java?! ");
        List<String> tokens = query.tokenize();
        assert tokens.equals(List.of("what", "is", "jvm", "in", "java"))
                : "Unexpected tokens: " + tokens;
    }

    private static void testJaccardSimilarityAndSorting() throws EmptyQueryException, KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        retriever.addDocument(new Document("D1", "java streams", "filter map", "Answer 1"));
        retriever.addDocument(new Document("D2", "java streams api", "stream pipeline", "Answer 2"));
        retriever.addDocument(new Document("D3", "python django", "web framework", "Answer 3"));

        List<Result> results = retriever.retrieve(new Query("java streams"));
        assert results.size() == 2 : "Zero-score D3 should be filtered out, got: " + results.size();
        assert results.get(0).getDocument().getId().equals("D1") : "D1 should rank first.";
        assert Math.abs(results.get(0).getScore() - 1.0) < 1e-9 : "Expected score 1.0 for exact match.";
        assert results.get(0).getScore() > results.get(1).getScore() : "Results must be sorted descending.";
    }

    private static void testFindByIdAndUpdate() {
        InMemoryRetriever retriever = new InMemoryRetriever();
        retriever.addDocument(new Document("D1", "Old Title", "old content", "Old Answer"));
        retriever.addDocument(new Document("D1", "New Title", "new content", "New Answer"));

        assert retriever.size() == 1 : "Updating existing ID should not create duplicate.";
        assert retriever.findById("D1").isPresent() : "Expected D1 to exist.";
        assert retriever.findById("D1").get().getTitle().equals("New Title") : "Expected updated title.";
        assert retriever.findById("MISSING").isEmpty() : "Expected empty Optional for missing ID.";
    }

    private static void testResponseDeciderBoundaries() {
        ResponseDecider decider = new ResponseDecider();
        Document doc = new Document("D1", "Title", "content", "Direct Answer");

        assert decider.decide(Collections.emptyList()).equals("I don't know.");
        assert decider.decide((Result) null).equals("I don't know.");
        assert decider.decide(new Result(doc, 0.75)).equals("Direct Answer");
        assert decider.decide(new Result(doc, 0.90)).equals("Direct Answer");
        assert decider.decide(new Result(doc, 0.7499)).equals("Low confidence: Direct Answer");
        assert decider.decide(new Result(doc, 0.40)).equals("Low confidence: Direct Answer");
        assert decider.decide(new Result(doc, 0.3999)).equals("I don't know.");
        assert decider.decide(new Result(doc, 0.10)).equals("I don't know.");
    }

    private static void testEndToEndThreeQueryTypes() throws EmptyQueryException, KnowledgeBaseEmptyException {
        InMemoryRetriever retriever = new InMemoryRetriever();
        ResponseDecider decider = new ResponseDecider();
        int count = Main.loadSampleDocuments(retriever);
        assert count == 12 : "Expected 12 sample documents.";

        // 1. Exact match (>= 0.75)
        List<Result> exact = retriever.retrieve(new Query("What is JVM in Java?"));
        assert !exact.isEmpty() && exact.get(0).getScore() >= 0.75 : "Exact match should score >= 0.75.";
        assert !decider.decide(exact).startsWith("Low confidence:") && !decider.decide(exact).equals("I don't know.");

        // 2. Partial/vague match (0.40 - 0.75)
        List<Result> partial = retriever.retrieve(new Query("polymorphism in java"));
        assert !partial.isEmpty() : "Partial match should return results.";
        double partialScore = partial.get(0).getScore();
        assert partialScore >= 0.40 && partialScore < 0.75
                : "Expected partial score in [0.40, 0.75), got: " + partialScore;
        assert decider.decide(partial).startsWith("Low confidence: ");

        // 3. Unrelated question (< 0.40)
        List<Result> unrelated = retriever.retrieve(new Query("What is the cafeteria lunch menu today?"));
        double unrelatedScore = unrelated.isEmpty() ? 0.0 : unrelated.get(0).getScore();
        assert unrelatedScore < 0.40 : "Expected unrelated score < 0.40, got: " + unrelatedScore;
        assert decider.decide(unrelated).equals("I don't know.");
    }

    private static void testEnvConfigAndGeminiGuardrail() throws Exception {
        Path tempEnv = Files.createTempFile("ckr-test", ".env");
        try {
            Files.writeString(tempEnv, "# comment\nTEST_KEY_SAMPLE='secret-123'\n");
            assert EnvConfig.get("TEST_KEY_SAMPLE", tempEnv).equals("secret-123")
                    : "Expected EnvConfig to parse quoted .env value.";
        } finally {
            Files.deleteIfExists(tempEnv);
        }

        String sampleGeminiJson = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello\\nWorld\"}]}}]}";
        assert JsonUtil.extractGeminiText(sampleGeminiJson).equals("Hello\nWorld")
                : "Expected JsonUtil.extractGeminiText to unescape response text.";

        GeminiService gemini = new GeminiService("dummy-key", GeminiService.DEFAULT_MODEL);
        Document doc = new Document("D1", "What is JVM", "java virtual machine", "JVM runs bytecode.");
        GeminiService.GenerationResult blocked = gemini.generateGroundedAnswer(
                new Query("cafeteria menu"), List.of(new Result(doc, 0.20)));
        assert blocked.status().equals("BLOCKED") : "Expected BLOCKED status below 0.40.";

        GeminiService unconfigured = new GeminiService("", GeminiService.DEFAULT_MODEL);
        GeminiService.GenerationResult missingKey = unconfigured.generateGroundedAnswer(
                new Query("What is JVM"), List.of(new Result(doc, 1.00)));
        assert missingKey.status().equals("UNCONFIGURED") : "Expected UNCONFIGURED status when key is empty.";

        GeminiService.GenerationResult fallbackUnconfigured = unconfigured.generateAnswer(
                new Query("Who won the cup"), List.of(new Result(doc, 0.10)), true);
        assert fallbackUnconfigured.status().equals("UNCONFIGURED")
                : "Expected UNCONFIGURED when fallback enabled without API key.";
    }

    private static void testDocumentLoaderAndSemanticMath() throws Exception {
        InMemoryRetriever csvRetriever = new InMemoryRetriever();
        int csvCount = DocumentLoader.loadFromCsv(Main.DEFAULT_CSV_PATH, csvRetriever);
        assert csvCount >= 500 : "Expected at least 500 CSV documents, got: " + csvCount;
        assert csvRetriever.findById("DOC-500").isPresent() : "Expected DOC-500 from CSV.";

        Path tempTxt = Files.createTempFile("ckr-txt", ".txt");
        try {
            Files.writeString(tempTxt, "# sample\nTXT-1|What is HTTP|http protocol web|HTTP transfers web pages.\n");
            InMemoryRetriever txtRetriever = new InMemoryRetriever();
            int txtCount = DocumentLoader.loadFromTxt(tempTxt, txtRetriever);
            assert txtCount == 1 && txtRetriever.findById("TXT-1").isPresent()
                    : "Expected 1 TXT document loaded.";
        } finally {
            Files.deleteIfExists(tempTxt);
        }

        double identical = SemanticRetriever.calculateCosineSimilarity(
                new double[]{1.0, 2.0, 3.0}, new double[]{1.0, 2.0, 3.0});
        double orthogonal = SemanticRetriever.calculateCosineSimilarity(
                new double[]{1.0, 0.0}, new double[]{0.0, 1.0});
        assert Math.abs(identical - 1.0) < 1e-9 : "Identical vectors should have cosine 1.0.";
        assert Math.abs(orthogonal) < 1e-9 : "Orthogonal vectors should have cosine 0.0.";

        assert SemanticRetriever.calibrateScore(0.82) == 1.0 : "Expected calibrated ceiling 1.0.";
        assert SemanticRetriever.calibrateScore(0.52) == 0.0 : "Expected calibrated floor 0.0.";

        List<double[]> parsed = JsonUtil.extractEmbeddingVectors("{\"embedding\":{\"values\":[0.5,-0.25,0.125]}}");
        assert parsed.size() == 1 && parsed.get(0).length == 3 : "Expected 1 vector of length 3.";
    }

    private static void testWebServerRoutesAndApi() throws Exception {
        WebServer server = new WebServer(new GeminiService("", GeminiService.DEFAULT_MODEL));
        server.start(0);
        try (HttpClient client = HttpClient.newHttpClient()) {
            String baseUrl = "http://127.0.0.1:" + server.getPort();

            for (String route : List.of("/", "/how-it-works", "/scoring", "/knowledge-base")) {
                HttpResponse<String> pageRes = client.send(
                        HttpRequest.newBuilder(URI.create(baseUrl + route)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assert pageRes.statusCode() == 200 : "Expected 200 for " + route;
                assert pageRes.body().contains("Confidence Knowledge Retriever") : "Missing layout on " + route;
            }

            // Test exact match via /api/ask
            HttpResponse<String> exactRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/ask"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"What is JVM in Java?\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert exactRes.statusCode() == 200 : "Expected 200 for exact /api/ask";
            assert exactRes.body().contains("\"tier\":\"HIGH\"") : "Expected HIGH tier: " + exactRes.body();

            // Test blank input via /api/ask
            HttpResponse<String> emptyRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/ask"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"   \"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert emptyRes.statusCode() == 400 : "Expected 400 for blank query";
            assert emptyRes.body().contains("EmptyQueryException") : "Expected EmptyQueryException errorType";

            // Test GET & POST /api/documents
            HttpResponse<String> addRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/documents"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"id\":\"DOC-13\",\"title\":\"What is Docker\",\"content\":\"docker containers\",\"answer\":\"Docker packages apps in containers.\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assert addRes.statusCode() == 201 : "Expected 201 for adding document";

            HttpResponse<String> docsRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/api/documents")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assert docsRes.statusCode() == 200 && docsRes.body().contains("DOC-13")
                    : "Expected DOC-13 in /api/documents";
        } finally {
            server.stop();
        }
    }
}
