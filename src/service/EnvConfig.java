package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads configuration values from process environment variables with fallback to a local .env file.
 */
public final class EnvConfig {

    private static final Path DEFAULT_ENV_PATH = Path.of(".env");

    private EnvConfig() {
    }

    /**
     * Returns the configured value for {@code key}, checking OS env vars first and then {@code .env}.
     */
    public static String get(String key) {
        return get(key, DEFAULT_ENV_PATH);
    }

    /**
     * Returns the configured value for {@code key} using an explicit {@code .env} path fallback.
     */
    public static String get(String key, Path envFile) {
        String envValue = System.getenv(key);
        if (envValue != null && !envValue.isBlank()) {
            return envValue.trim();
        }
        Map<String, String> fileVars = loadEnvFile(envFile);
        return fileVars.getOrDefault(key, "");
    }

    static Map<String, String> loadEnvFile(Path path) {
        Map<String, String> values = new HashMap<>();
        if (path == null || !Files.isRegularFile(path)) {
            return values;
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eqIndex = line.indexOf('=');
                if (eqIndex <= 0) {
                    continue;
                }
                String k = line.substring(0, eqIndex).trim();
                String v = line.substring(eqIndex + 1).trim();
                if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                    if (v.length() >= 2) {
                        v = v.substring(1, v.length() - 1);
                    }
                }
                values.put(k, v);
            }
        } catch (IOException ignored) {
            // Return whatever was parsed or empty map if unreadable.
        }
        return values;
    }
}
