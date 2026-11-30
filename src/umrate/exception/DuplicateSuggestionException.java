package umrate.exception;

/**
 * Thrown when: the suggested course or place is already listed, or this student already suggested it (R17).
 * Thrown in: SuggestionManager.addSuggestion()
 */
public class DuplicateSuggestionException extends UMRateException {

    public DuplicateSuggestionException() {
        super("This is already listed, or you already suggested it");
    }

    public DuplicateSuggestionException(String message) {
        super(message);
    }
}
