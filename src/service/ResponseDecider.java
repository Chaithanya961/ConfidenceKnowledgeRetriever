package service;

import model.Result;

import java.util.List;

/**
 * Applies confidence threshold rules to ranked retrieval results to produce a final response.
 */
public class ResponseDecider {

    public static final double HIGH_CONFIDENCE_THRESHOLD = 0.75;
    public static final double LOW_CONFIDENCE_THRESHOLD = 0.40;
    public static final String UNKNOWN_RESPONSE = "I don't know.";

    /**
     * Evaluates the top-ranked result in the list and returns the thresholded response.
     */
    public String decide(List<Result> results) {
        if (results == null || results.isEmpty()) {
            return UNKNOWN_RESPONSE;
        }
        return decide(results.get(0));
    }

    /**
     * Applies confidence thresholds to a single top result.
     */
    public String decide(Result topResult) {
        if (topResult == null) {
            return UNKNOWN_RESPONSE;
        }
        double score = topResult.getScore();
        if (score >= HIGH_CONFIDENCE_THRESHOLD) {
            return topResult.getDocument().getAnswer();
        }
        if (score >= LOW_CONFIDENCE_THRESHOLD) {
            return "Low confidence: " + topResult.getDocument().getAnswer();
        }
        return UNKNOWN_RESPONSE;
    }
}
