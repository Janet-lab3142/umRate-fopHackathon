package umrate.exception;

/**
 * Thrown when: The photo is not JPG / PNG, or its Base64 does not decode (R14, stretch goal).
 * Thrown in: ReviewManager.addReview()
 */
public class InvalidImageException extends UMRateException {

    public InvalidImageException() {
        super("Choose a JPG or PNG photo");
    }

    public InvalidImageException(String message) {
        super(message);
    }
}
