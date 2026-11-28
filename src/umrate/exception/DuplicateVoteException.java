package umrate.exception;

/**
 * Thrown when: The student already marked this review as helpful (R13).
 * Thrown in: ReviewManager.addVote()
 */
public class DuplicateVoteException extends UMRateException {

    public DuplicateVoteException() {
        super("You already marked this review as helpful");
    }

    public DuplicateVoteException(String message) {
        super(message);
    }
}
