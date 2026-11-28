package umrate.exception;

/**
 * Thrown when: The student already rated this item, or this party this semester (R4, R5).
 * Thrown in: RateableItem.checkCanRate()
 */
public class DuplicateRatingException extends UMRateException {

    public DuplicateRatingException() {
        super("You already rated this; edit it in My Reviews");
    }

    public DuplicateRatingException(String message) {
        super(message);
    }
}
