package umrate.exception;

/**
 * Thrown when: Matric no. is not 1 letter + 7 digits (R2).
 * Thrown in: UserManager.register()
 */
public class InvalidMatricException extends UMRateException {

    public InvalidMatricException() {
        super("Invalid matric no., e.g. U2102345");
    }

    public InvalidMatricException(String message) {
        super(message);
    }
}
