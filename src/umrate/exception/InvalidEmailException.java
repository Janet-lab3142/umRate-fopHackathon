package umrate.exception;

/** Thrown when a registration email is not a UM Siswamail address. */
public class InvalidEmailException extends UMRateException {

    public InvalidEmailException() {
        super("Use an email address ending with @siswa.um.edu.my");
    }
}

