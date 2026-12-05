package umrate.exception;

/**
 * Thrown when: The frontend calls an /api/ address that does not exist.
 * Thrown in: ApiServer.handleApi()
 */
public class ApiRouteNotFoundException extends UMRateException {

    public ApiRouteNotFoundException() {
        super("API route not found");
    }

    public ApiRouteNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}
