package umrate.exception;

/**
 * Thrown when: Matric no. not found or wrong password.
 * Thrown in: UserManager.login()
 */
public class InvalidLoginException extends UMRateException {

    public InvalidLoginException() {
        super("Wrong matric no. or password");
    }

    public InvalidLoginException(String message) {
        super(message);
    }
}
