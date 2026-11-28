package umrate.exception;

/**
 * Thrown when: The matric no. is already registered (R2).
 * Thrown in: UserManager.register()
 */
public class DuplicateUserException extends UMRateException {

    public DuplicateUserException() {
        super("This matric no. is already registered");
    }

    public DuplicateUserException(String message) {
        super(message);
    }
}
