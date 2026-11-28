package umrate.exception;

/**
 * Thrown when: An array is full (R12).
 * Thrown in: the managers' add...() methods
 */
public class StorageFullException extends UMRateException {

    public StorageFullException() {
        super("Storage full");
    }

    public StorageFullException(String message) {
        super(message);
    }
}
