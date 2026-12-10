package model;

import java.util.Objects;

/**
 * Represents a single knowledge base entry with a title, searchable content, and canonical answer.
 */
public class Document {

    private final String id;
    private final String title;
    private final String content;
    private final String answer;

    public Document(String id, String title, String content, String answer) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Document id must not be null or blank.");
        }
        this.id = id.trim();
        this.title = Objects.requireNonNull(title, "Document title must not be null.");
        this.content = Objects.requireNonNull(content, "Document content must not be null.");
        this.answer = Objects.requireNonNull(answer, "Document answer must not be null.");
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getAnswer() {
        return answer;
    }

    @Override
    public String toString() {
        return "Document{id='" + id + "', title='" + title + "'}";
    }
}
