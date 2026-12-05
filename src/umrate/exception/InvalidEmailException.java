package umrate.exception;

/** Thrown when a registration email is not the student's own UM Siswamail (matricNo@siswa.um.edu.my). */
public class InvalidEmailException extends UMRateException {

    public InvalidEmailException() {
        super("Use your own Siswamail: your matric no. followed by @siswa.um.edu.my");
    }

    public InvalidEmailException(String message) {
        super(message);
    }
}

