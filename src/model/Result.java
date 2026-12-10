package model;

import java.util.Objects;

/**
 * Pairs a matched Document with its calculated similarity confidence score in [0.0, 1.0].
 */
public class Result {

    private final Document document;
    private final double confidenceScore;

    public Result(Document document, double confidenceScore) {
        this.document = Objects.requireNonNull(document, "Result document must not be null.");
        this.confidenceScore = confidenceScore;
    }

    public Document getDocument() {
        return document;
    }

    public double getConfidenceScore() {
        return confidenceScore;
    }

    /**
     * Alias for {@link #getConfidenceScore()} for concise comparator references.
     */
    public double getScore() {
        return confidenceScore;
    }

    @Override
    public String toString() {
        return String.format("Result{id='%s', title='%s', score=%.4f}",
                document.getId(), document.getTitle(), confidenceScore);
    }
}
