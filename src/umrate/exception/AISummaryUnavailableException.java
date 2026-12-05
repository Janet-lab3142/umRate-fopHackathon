package umrate.exception;

/**
 * Thrown when: An item has fewer than 3 visible reviews, or the AI service gave no summary.
 * Thrown in: ApiServer (GET /api/items/{id}/summary)
 */
public class AISummaryUnavailableException extends UMRateException {

    public AISummaryUnavailableException() {
        super("The AI summary is currently unavailable");
    }

    public AISummaryUnavailableException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 503;
    }
}
