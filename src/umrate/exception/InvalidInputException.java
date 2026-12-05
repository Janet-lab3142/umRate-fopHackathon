package umrate.exception;

/**
 * Thrown when: a required field is empty or not valid (a report with no reason, a listing with no name or course code, a sign-up with no name).
 * Thrown in: UserManager.register(), ItemManager.addItem(), ReviewManager.addReport(); ApiServer also turns IllegalArgumentException into this.
 */
public class InvalidInputException extends UMRateException {

    public InvalidInputException() {
        super("Some of the information is missing or not valid");
    }

    public InvalidInputException(String message) {
        super(message);
    }
}
