package umrate.exception;

/**
 * Thrown when: a new password is shorter than UserManager.MIN_PASSWORD characters.
 * Thrown in: UserManager.checkNewAccount()
 */
public class InvalidPasswordException extends UMRateException {

    public InvalidPasswordException() {
        super("Use a password with at least 8 characters");
    }

    public InvalidPasswordException(String message) {
        super(message);
    }
}
