package umrate.exception;

/**
 * Thrown when: A review has no photo, is hidden, or its photo file is missing.
 * Thrown in: FileHandler.loadPhoto(), ApiServer (GET /api/photos/{id})
 */
public class PhotoNotFoundException extends UMRateException {

    public PhotoNotFoundException() {
        super("Photo not found");
    }

    public PhotoNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}
