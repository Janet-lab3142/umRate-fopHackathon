package umrate.exception;

/**
 * Thrown when: the student already reported this review (R15).
 * Thrown in: ReviewManager.addReport()
 */
public class DuplicateReportException extends UMRateException {

    public DuplicateReportException() {
        super("You already reported this review");
    }

    public DuplicateReportException(String message) {
        super(message);
    }
}
