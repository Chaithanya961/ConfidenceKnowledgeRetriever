package service;

import exception.EmptyQueryException;
import exception.KnowledgeBaseEmptyException;
import model.Document;
import model.Query;
import model.Result;
import web.JsonUtil;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semantic {@link Retriever} implementation using Gemini text embeddings, disk caching, and calibrated Cosine Similarity,
 * falling back cleanly to {@link InMemoryRetriever} (Jaccard) for uncached docs or when offline.
 */
public class SemanticRetriever implements Retriever {

    public static final String DEFAULT_EMBEDDING_MODEL = "gemini-embedding-001";
    public static final Path DEFAULT_CACHE_PATH = Path.of("data/embeddings.cache");
    private static final String EMBED_URL_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:embedContent?key=%s";
    private static final String BATCH_EMBED_URL_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:batchEmbedContents?key=%s";
    private static final Pattern RETRY_SECONDS_PATTERN =
            Pattern.compile("retry in ([0-9]+(?:\\.[0-9]+)?)s", Pattern.CASE_INSENSITIVE);

    // Calibrated bounds observed on gemini-embedding-001 so unrelated queries stay < 0.40 and paraphrases reach >= 0.75.
    private static final double RAW_COSINE_FLOOR = 0.52;
    private static final double RAW_COSINE_CEIL = 0.82;

    private final List<Document> documents = new ArrayList<>();
    private final Map<String, Document> documentIndex = new HashMap<>();
    private final Map<String, double[]> embeddingCache = new HashMap<>();
    private final InMemoryRetriever fallbackRetriever = new InMemoryRetriever();

    private final String apiKey;
    private final String embeddingModel;
    private final Path cachePath;
    private final HttpClient httpClient;

    public SemanticRetriever() {
        this(EnvConfig.get("GEMINI_API_KEY"), DEFAULT_EMBEDDING_MODEL, DEFAULT_CACHE_PATH);
    }

    public SemanticRetriever(String apiKey, String embeddingModel) {
        this(apiKey, embeddingModel, null);
    }

    public SemanticRetriever(String apiKey, String embeddingModel, Path cachePath) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.embeddingModel = (embeddingModel == null || embeddingModel.isBlank())
                ? DEFAULT_EMBEDDING_MODEL
                : embeddingModel.trim();
        this.cachePath = cachePath;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isSemanticAvailable() {
        return !apiKey.isEmpty();
    }

    public synchronized int getCachedEmbeddingCount() {
        return embeddingCache.size();
    }

    @Override
    public synchronized void addDocument(Document doc) {
        Objects.requireNonNull(doc, "Document must not be null.");
        if (documentIndex.containsKey(doc.getId())) {
            documents.removeIf(existing -> existing.getId().equals(doc.getId()));
            embeddingCache.remove(doc.getId());
        }
        documents.add(doc);
        documentIndex.put(doc.getId(), doc);
        fallbackRetriever.addDocument(doc);
    }

    public synchronized List<Document> getAllDocuments() {
        return List.copyOf(documents);
    }

    /**
     * Loads cached embeddings from disk immediately without network calls.
     */
    public synchronized int loadCachedEmbeddingsOnly() {
        if (!isSemanticAvailable() || documents.isEmpty()) {
            return 0;
        }
        loadCacheFromDisk();
        return embeddingCache.size();
    }

    /**
     * Loads cached embeddings from disk and batch-embeds any remaining documents via Gemini with rate-limit backoff.
     */
    public boolean preloadEmbeddings() {
        if (!isSemanticAvailable()) {
            return false;
        }
        List<Document> uncached;
        synchronized (this) {
            if (documents.isEmpty()) {
                return false;
            }
            loadCacheFromDisk();
            uncached = documents.stream()
                    .filter(doc -> !embeddingCache.containsKey(doc.getId()))
                    .toList();
        }
        if (uncached.isEmpty()) {
            return true;
        }

        // Batch in chunks of 25 and honor free-tier 100/min quota smoothly.
        for (int start = 0; start < uncached.size(); start += 25) {
            List<Document> batch = uncached.subList(start, Math.min(start + 25, uncached.size()));
            List<double[]> vectors = fetchBatchDocumentEmbeddings(batch);
            if (vectors.size() != batch.size()) {
                return false;
            }
            synchronized (this) {
                for (int i = 0; i < batch.size(); i++) {
                    embeddingCache.put(batch.get(i).getId(), vectors.get(i));
                }
                saveCacheToDisk();
            }
            if (start + 25 < uncached.size()) {
                sleepQuietly(500);
            }
        }
        return true;
    }

    /**
     * Starts background embedding backfill on a daemon thread so the server answers requests immediately.
     */
    public void preloadEmbeddingsAsync() {
        Thread worker = new Thread(() -> {
            boolean done = preloadEmbeddings();
            System.out.println("Semantic embeddings ready: " + done
                    + " (" + getCachedEmbeddingCount() + "/" + getAllDocuments().size() + " cached)");
        }, "embedding-preloader");
        worker.setDaemon(true);
        worker.start();
    }

    @Override
    public List<Result> retrieve(Query query) throws EmptyQueryException, KnowledgeBaseEmptyException {
        List<Document> snapshot;
        Map<String, double[]> vectorsSnapshot;
        synchronized (this) {
            if (documents.isEmpty()) {
                throw new KnowledgeBaseEmptyException("Knowledge base is empty. Add documents before querying.");
            }
            loadCacheFromDisk();
            snapshot = List.copyOf(documents);
            vectorsSnapshot = Map.copyOf(embeddingCache);
        }

        if (query == null || query.getRawText() == null || query.getRawText().isBlank()) {
            throw new EmptyQueryException("Query cannot be null or blank.");
        }
        List<String> queryTokens = query.tokenize();
        if (queryTokens.isEmpty()) {
            throw new EmptyQueryException("Query must contain at least one alphanumeric word.");
        }

        if (!isSemanticAvailable() || vectorsSnapshot.isEmpty()) {
            return fallbackRetriever.retrieve(query);
        }

        double[] queryVector = fetchSingleEmbedding(query.getRawText(), "RETRIEVAL_QUERY");
        if (queryVector.length == 0) {
            return fallbackRetriever.retrieve(query);
        }

        return snapshot.stream()
                .map(doc -> {
                    double[] docVec = vectorsSnapshot.get(doc.getId());
                    double score = (docVec != null)
                            ? calibrateScore(calculateCosineSimilarity(queryVector, docVec))
                            : Math.max(
                                    fallbackRetriever.calculateJaccardSimilarity(queryTokens, Query.tokenize(doc.getTitle())),
                                    fallbackRetriever.calculateJaccardSimilarity(queryTokens, Query.tokenize(doc.getContent())));
                    return new Result(doc, score);
                })
                .filter(result -> result.getScore() > 0.0)
                .sorted(Comparator.comparingDouble(Result::getScore).reversed())
                .toList();
    }

    /**
     * Computes Cosine Similarity between two numeric embedding vectors.
     */
    public static double calculateCosineSimilarity(double[] a, double[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            return 0.0;
        }
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        double denom = Math.sqrt(normA) * Math.sqrt(normB);
        return denom == 0.0 ? 0.0 : dot / denom;
    }

    /**
     * Rescales raw dense-embedding cosine similarity to [0.0, 1.0] for threshold compatibility.
     */
    public static double calibrateScore(double rawCosine) {
        double scaled = (rawCosine - RAW_COSINE_FLOOR) / (RAW_COSINE_CEIL - RAW_COSINE_FLOOR);
        return Math.max(0.0, Math.min(1.0, scaled));
    }

    private void loadCacheFromDisk() {
        if (cachePath == null || !Files.isRegularFile(cachePath)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(cachePath, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|", 3);
                if (parts.length < 3) {
                    continue;
                }
                String docId = parts[0];
                String expectedHash = parts[1];
                Document doc = documentIndex.get(docId);
                if (doc == null || !computeTextHash(doc).equals(expectedHash)) {
                    continue;
                }
                if (embeddingCache.containsKey(docId)) {
                    continue;
                }
                String[] nums = parts[2].split(",");
                double[] vec = new double[nums.length];
                for (int i = 0; i < nums.length; i++) {
                    vec[i] = Double.parseDouble(nums[i]);
                }
                embeddingCache.put(docId, vec);
            }
        } catch (IOException | NumberFormatException ignored) {
            // Recompute missing or corrupted cache entries via API.
        }
    }

    private void saveCacheToDisk() {
        if (cachePath == null) {
            return;
        }
        try {
            if (cachePath.getParent() != null) {
                Files.createDirectories(cachePath.getParent());
            }
            try (BufferedWriter writer = Files.newBufferedWriter(cachePath, StandardCharsets.UTF_8)) {
                for (Document doc : documents) {
                    double[] vec = embeddingCache.get(doc.getId());
                    if (vec == null || vec.length == 0) {
                        continue;
                    }
                    writer.write(doc.getId());
                    writer.write('|');
                    writer.write(computeTextHash(doc));
                    writer.write('|');
                    for (int i = 0; i < vec.length; i++) {
                        if (i > 0) {
                            writer.write(',');
                        }
                        writer.write(Double.toString(vec[i]));
                    }
                    writer.newLine();
                }
            }
        } catch (IOException ignored) {
            // Disk caching is an optimization; in-memory embeddings remain active.
        }
    }

    private static String computeTextHash(Document doc) {
        return Integer.toHexString(embeddingModelSafeText(doc).hashCode());
    }

    private static String embeddingModelSafeText(Document doc) {
        return doc.getTitle() + ". " + doc.getContent();
    }

    private static long parseRetryWaitMillis(String responseBody, long fallbackMillis) {
        Matcher m = RETRY_SECONDS_PATTERN.matcher(responseBody == null ? "" : responseBody);
        if (m.find()) {
            double seconds = Double.parseDouble(m.group(1));
            return Math.max(2000L, Math.min(70000L, (long) Math.ceil((seconds + 1.5) * 1000.0)));
        }
        return fallbackMillis;
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private double[] fetchSingleEmbedding(String text, String taskType) {
        try {
            String body = String.format(Locale.ROOT,
                    "{\"content\":{\"parts\":[{\"text\":\"%s\"}]},\"taskType\":\"%s\"}",
                    JsonUtil.escape(text), taskType);
            String url = String.format(Locale.ROOT, EMBED_URL_TEMPLATE, embeddingModel, apiKey);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return new double[0];
            }
            List<double[]> vectors = JsonUtil.extractEmbeddingVectors(response.body());
            return vectors.isEmpty() ? new double[0] : vectors.get(0);
        } catch (Exception e) {
            return new double[0];
        }
    }

    private List<double[]> fetchBatchDocumentEmbeddings(List<Document> batch) {
        StringBuilder requestsJson = new StringBuilder("[");
        for (int i = 0; i < batch.size(); i++) {
            if (i > 0) {
                requestsJson.append(',');
            }
            Document doc = batch.get(i);
            requestsJson.append(String.format(Locale.ROOT,
                    "{\"model\":\"models/%s\",\"content\":{\"parts\":[{\"text\":\"%s\"}]},\"taskType\":\"RETRIEVAL_DOCUMENT\"}",
                    embeddingModel, JsonUtil.escape(embeddingModelSafeText(doc))));
        }
        requestsJson.append(']');

        String body = "{\"requests\":" + requestsJson + "}";
        String url = String.format(Locale.ROOT, BATCH_EMBED_URL_TEMPLATE, embeddingModel, apiKey);

        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(25))
                        .header("Content-Type", "application/json; charset=UTF-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 429 || response.statusCode() >= 500) {
                    long waitMs = parseRetryWaitMillis(response.body(), attempt * 15000L);
                    System.err.println("Embedding batch rate-limited (HTTP " + response.statusCode()
                            + "), waiting " + (waitMs / 1000) + "s before retry " + attempt + "/5...");
                    sleepQuietly(waitMs);
                    continue;
                }
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    System.err.println("Embedding batch failed HTTP " + response.statusCode()
                            + ": " + JsonUtil.extractErrorMessage(response.body()));
                    return List.of();
                }
                return JsonUtil.extractEmbeddingVectors(response.body());
            } catch (Exception e) {
                System.err.println("Embedding batch exception on attempt " + attempt + ": " + e.getMessage());
                sleepQuietly(attempt * 2000L);
            }
        }
        return List.of();
    }
}
