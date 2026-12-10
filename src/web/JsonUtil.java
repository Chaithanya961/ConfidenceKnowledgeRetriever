package web;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight JSON serialization and flat-object parsing utilities with zero external dependencies.
 */
public final class JsonUtil {

    private static final Pattern JSON_STRING_FIELD =
            Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|null)");
    private static final Pattern TEXT_FIELD =
            Pattern.compile("\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern MESSAGE_FIELD =
            Pattern.compile("\"message\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern VALUES_ARRAY =
            Pattern.compile("\"values\"\\s*:\\s*\\[([^\\]]*)\\]");

    private JsonUtil() {
    }

    /**
     * Escapes a string for safe embedding inside a JSON string literal.
     */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    /**
     * Serializes a list of strings as a JSON string array.
     */
    public static String toJsonStringArray(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(escape(items.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

    /**
     * Parses flat key/string-value pairs from a simple JSON object payload.
     */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.isBlank()) {
            return result;
        }
        Matcher matcher = JSON_STRING_FIELD.matcher(json);
        while (matcher.find()) {
            String key = unescape(matcher.group(1));
            String rawVal = matcher.group(2);
            result.put(key, rawVal == null ? null : unescape(rawVal));
        }
        return result;
    }

    /**
     * Extracts the generated candidate text from a Gemini generateContent JSON response.
     */
    public static String extractGeminiText(String json) {
        if (json == null || json.isBlank()) {
            return "";
        }
        Matcher matcher = TEXT_FIELD.matcher(json);
        if (matcher.find()) {
            return unescape(matcher.group(1)).trim();
        }
        return "";
    }

    /**
     * Extracts an error message field from a JSON error response, if present.
     */
    public static String extractErrorMessage(String json) {
        if (json == null || json.isBlank()) {
            return "";
        }
        Matcher matcher = MESSAGE_FIELD.matcher(json);
        if (matcher.find()) {
            return unescape(matcher.group(1)).trim();
        }
        return "";
    }

    /**
     * Extracts all float vectors from Gemini embedContent or batchEmbedContents JSON responses.
     */
    public static List<double[]> extractEmbeddingVectors(String json) {
        List<double[]> vectors = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return vectors;
        }
        Matcher matcher = VALUES_ARRAY.matcher(json);
        while (matcher.find()) {
            String rawNumbers = matcher.group(1).trim();
            if (rawNumbers.isEmpty()) {
                vectors.add(new double[0]);
                continue;
            }
            String[] parts = rawNumbers.split(",");
            double[] vec = new double[parts.length];
            for (int i = 0; i < parts.length; i++) {
                vec[i] = Double.parseDouble(parts[i].trim());
            }
            vectors.add(vec);
        }
        return vectors;
    }

    private static String unescape(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                switch (next) {
                    case '"', '\\', '/' -> sb.append(next);
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 < text.length()) {
                            String hex = text.substring(i + 1, i + 5);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
