package umrate.exception;

/**
 * Parent of every UM-Rate exception (spec section 7).
 * ApiServer catches this type in one place and sends {"error": getMessage()} to the frontend
 * with getHttpStatus() as the HTTP status code.
 * Owner: Member B.
 */
public class UMRateException extends Exception {

    public UMRateException(String message) {
        super(message);
    }

    /** 400 by default. Subclasses override when another code fits better (401, 403, 404). */
    public int getHttpStatus() {
        return 400;
    }
}
