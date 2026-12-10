package model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Represents a user query and provides text normalization and tokenization.
 */
public class Query {

    private final String rawText;

    public Query(String rawText) {
        this.rawText = rawText;
    }

    public String getRawText() {
        return rawText;
    }

    /**
     * Normalizes and tokenizes this query's raw text into lowercase alphanumeric words.
     */
    public List<String> tokenize() {
        return tokenize(rawText);
    }

    /**
     * Lowercases text, strips punctuation, and splits into non-empty word tokens.
     */
    public static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        String normalized = text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(normalized.split("\\s+"))
                .filter(token -> !token.isEmpty())
                .toList();
    }

    @Override
    public String toString() {
        return "Query{rawText='" + rawText + "'}";
    }
}
