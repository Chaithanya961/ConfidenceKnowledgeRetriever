package service;

import model.Document;
import model.Query;
import model.Result;
import web.JsonUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * Grounded Generative AI client (Gemini API) gated by retrieval confidence thresholds.
 */
public class GeminiService {

    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";
    private static final String API_URL_TEMPLATE =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s";

    /**
     * Outcome of a confidence-gated generation attempt.
     */
    public record GenerationResult(String status, String text, String model) {
    }

    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;

    public GeminiService() {
        this(EnvConfig.get("GEMINI_API_KEY"), resolveModel(EnvConfig.get("GEMINI_MODEL")));
    }

    public GeminiService(String apiKey, String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = resolveModel(model);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    private static String resolveModel(String configured) {
        return (configured == null || configured.isBlank()) ? DEFAULT_MODEL : configured.trim();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String getModel() {
        return model;
    }

    /**
     * Generates a Gemini response grounded in retrieved documents when confidence meets the 0.40 threshold
     * (strict RAG mode; blocks calls below 0.40).
     */
    public GenerationResult generateGroundedAnswer(Query query, List<Result> results) {
        return generateAnswer(query, results, false);
    }

    /**
     * Generates a Gemini response, either blocking below 0.40 (strict mode) or falling back to general knowledge.
     */
    public GenerationResult generateAnswer(Query query, List<Result> results, boolean allowGeneralFallback) {
        double topScore = (results == null || results.isEmpty()) ? 0.0 : results.get(0).getScore();
        boolean belowThreshold = (results == null || results.isEmpty()
                || topScore < ResponseDecider.LOW_CONFIDENCE_THRESHOLD);

        if (belowThreshold && !allowGeneralFallback) {
            return new GenerationResult(
                    "BLOCKED",
                    String.format(Locale.ROOT,
                            "Skipped Gemini AI call because top confidence (%.2f) is below 0.40 — preventing hallucination.",
                            topScore),
                    model);
        }

        if (!isConfigured()) {
            return new GenerationResult(
                    "UNCONFIGURED",
                    "Gemini API key is not configured (set GEMINI_API_KEY in .env or environment).",
                    model);
        }

        String prompt = belowThreshold
                ? buildGeneralFallbackPrompt(query, topScore)
                : buildGroundedPrompt(query, results);
        String successStatus = belowThreshold ? "GENERAL_FALLBACK" : "GENERATED";
        return invokeGemini(prompt, successStatus);
    }

    private GenerationResult invokeGemini(String prompt, String successStatus) {
        String requestBody = String.format(Locale.ROOT,
                "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\"%s\"}]}]}",
                JsonUtil.escape(prompt));

        try {
            String url = String.format(Locale.ROOT, API_URL_TEMPLATE, model, apiKey);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String apiError = JsonUtil.extractErrorMessage(response.body());
                String detail = apiError.isEmpty() ? ("HTTP " + response.statusCode()) : apiError;
                return new GenerationResult("ERROR", "Gemini API unavailable: " + detail, model);
            }

            String text = JsonUtil.extractGeminiText(response.body());
            if (text.isEmpty()) {
                return new GenerationResult("ERROR", "Gemini API returned an empty response.", model);
            }
            return new GenerationResult(successStatus, text, model);
        } catch (Exception e) {
            return new GenerationResult("ERROR", "Gemini API request failed: " + e.getMessage(), model);
        }
    }

    private String buildGeneralFallbackPrompt(Query query, double topScore) {
        return String.format(Locale.ROOT,
                "No strong match was found in the local knowledge base (top confidence %.2f < 0.40). "
                        + "Answer the user's question clearly in 2-4 concise sentences from general knowledge, "
                        + "and start by briefly noting that this comes from general Gemini AI knowledge rather than the local knowledge base.%n%nUser Question: %s",
                topScore, query.getRawText());
    }

    private String buildGroundedPrompt(Query query, List<Result> results) {
        double topScore = results.get(0).getScore();
        boolean highConfidence = topScore >= ResponseDecider.HIGH_CONFIDENCE_THRESHOLD;

        StringBuilder sb = new StringBuilder();
        sb.append("You are a helpful Java knowledge assistant in a Confidence-Gated RAG system.\n");
        sb.append("Answer the user's question in 2-3 clear, concise sentences using ONLY the retrieved knowledge base facts below.\n");
        sb.append("Do not invent facts outside the provided context.\n");
        if (!highConfidence) {
            sb.append("Note: The match confidence is LOW (").append(String.format(Locale.ROOT, "%.2f", topScore))
              .append("), so begin with a brief note that this is a partial match and relate only what the context supports.\n");
        }
        sb.append("\nUser Question: ").append(query.getRawText()).append("\n");
        sb.append("Top Confidence Score: ").append(String.format(Locale.ROOT, "%.2f", topScore)).append("\n\n");
        sb.append("Retrieved Knowledge Base Context:\n");

        int limit = Math.min(3, results.size());
        for (int i = 0; i < limit; i++) {
            Result r = results.get(i);
            Document doc = r.getDocument();
            sb.append(String.format(Locale.ROOT,
                    "- [%s] (score %.2f) %s | Keywords: %s | Answer: %s%n",
                    doc.getId(), r.getScore(), doc.getTitle(), doc.getContent(), doc.getAnswer()));
        }
        return sb.toString();
    }
}
