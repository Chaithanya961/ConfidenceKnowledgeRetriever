package exception;

/**
 * Thrown when a user submits a null, blank, or non-alphanumeric query.
 */
public class EmptyQueryException extends Exception {

    public EmptyQueryException(String message) {
        super(message);
    }
}
