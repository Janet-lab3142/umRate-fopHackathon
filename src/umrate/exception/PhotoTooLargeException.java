package umrate.exception;

/**
 * Thrown when: The photo is over 2 MB (R14, stretch goal).
 * Thrown in: ReviewManager.addReview()
 */
public class PhotoTooLargeException extends UMRateException {

    public PhotoTooLargeException() {
        super("Photo too large, the limit is 2 MB");
    }

    public PhotoTooLargeException(String message) {
        super(message);
    }
}
