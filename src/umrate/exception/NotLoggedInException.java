package umrate.exception;

/**
 * Thrown when: A guest tries to rate, vote or open My Reviews (R1).
 * Thrown in: ApiServer
 */
public class NotLoggedInException extends UMRateException {

    public NotLoggedInException() {
        super("Please log in first");
    }

    public NotLoggedInException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 401;
    }
}
