package umrate.exception;

/**
 * Thrown when: Comment is empty or not 10-500 characters (R7).
 * Thrown in: ReviewManager.addReview()
 */
public class InvalidCommentException extends UMRateException {

    public InvalidCommentException() {
        super("Comment must be 10-500 characters");
    }

    public InvalidCommentException(String message) {
        super(message);
    }
}
