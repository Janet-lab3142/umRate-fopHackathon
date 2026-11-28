package umrate.exception;

/**
 * Thrown when: A criterion is not a whole number 1-5 (R3).
 * Thrown in: Review constructor
 */
public class InvalidRatingException extends UMRateException {

    public InvalidRatingException() {
        super("Please give 1-5 stars for each criterion");
    }

    public InvalidRatingException(String message) {
        super(message);
    }
}
