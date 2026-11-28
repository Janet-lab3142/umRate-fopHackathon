package umrate.exception;

/**
 * Thrown when: A Student tries an Admin action (R10).
 * Thrown in: ItemManager / ReviewManager
 */
public class UnauthorizedActionException extends UMRateException {

    public UnauthorizedActionException() {
        super("No permission");
    }

    public UnauthorizedActionException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 403;
    }
}
