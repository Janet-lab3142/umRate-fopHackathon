package umrate.exception;

/**
 * Thrown when: the 6-digit sign-up code is missing, wrong, expired, tried too many times,
 * or a new code is asked for too soon.
 * Thrown in: OtpManager.issue() and OtpManager.verify()
 */
public class InvalidOtpException extends UMRateException {

    public InvalidOtpException() {
        super("The code is wrong. Check the 6-digit code in your Siswamail");
    }

    public InvalidOtpException(String message) {
        super(message);
    }
}
