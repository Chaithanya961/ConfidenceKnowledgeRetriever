package exception;

/**
 * Thrown when retrieval is attempted against an empty knowledge base.
 */
public class KnowledgeBaseEmptyException extends Exception {

    public KnowledgeBaseEmptyException(String message) {
        super(message);
    }
}
