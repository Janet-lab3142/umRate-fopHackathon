package umrate.exception;

/**
 * Thrown when: The review id does not exist, e.g. it was deleted.
 * Thrown in: ApiServer.findReview()
 */
public class ReviewNotFoundException extends UMRateException {

    public ReviewNotFoundException() {
        super("Review not found");
    }

    public ReviewNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}
