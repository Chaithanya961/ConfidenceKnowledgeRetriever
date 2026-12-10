package service;

import model.Document;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and persists knowledge base documents from CSV or pipe-delimited TXT files.
 */
public final class DocumentLoader {

    private DocumentLoader() {
    }

    /**
     * Loads documents from a CSV file (columns: id,title,content,answer) into the given retriever.
     */
    public static int loadFromCsv(Path csvPath, Retriever retriever) throws IOException {
        if (csvPath == null || !Files.isRegularFile(csvPath)) {
            return 0;
        }
        List<String> lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            List<String> fields = parseCsvLine(line);
            if (fields.size() < 4) {
                continue;
            }
            if (i == 0 && "id".equalsIgnoreCase(fields.get(0).trim())) {
                continue; // Skip header row
            }
            Document doc = new Document(
                    fields.get(0).trim(),
                    fields.get(1).trim(),
                    fields.get(2).trim(),
                    fields.get(3).trim()
            );
            retriever.addDocument(doc);
            count++;
        }
        return count;
    }

    /**
     * Loads documents from a pipe-delimited TXT file (id|title|content|answer) into the given retriever.
     */
    public static int loadFromTxt(Path txtPath, Retriever retriever) throws IOException {
        if (txtPath == null || !Files.isRegularFile(txtPath)) {
            return 0;
        }
        List<String> lines = Files.readAllLines(txtPath, StandardCharsets.UTF_8);
        int count = 0;
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\|", 4);
            if (parts.length < 4) {
                continue;
            }
            retriever.addDocument(new Document(
                    parts[0].trim(), parts[1].trim(), parts[2].trim(), parts[3].trim()
            ));
            count++;
        }
        return count;
    }

    /**
     * Appends a single document row to an existing CSV file.
     */
    public static void appendToCsv(Path csvPath, Document doc) throws IOException {
        if (csvPath == null || !Files.isRegularFile(csvPath)) {
            return;
        }
        String row = String.join(",",
                escapeCsv(doc.getId()),
                escapeCsv(doc.getTitle()),
                escapeCsv(doc.getContent()),
                escapeCsv(doc.getAnswer())) + System.lineSeparator();
        Files.writeString(csvPath, row, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }

    static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String escapeCsv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
