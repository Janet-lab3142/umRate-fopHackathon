package umrate.exception;

/**
 * Thrown when: a suggestion has no category, or its name is not 2 to 80 characters (R17).
 * Thrown in: Suggestion constructor, SuggestionManager.addSuggestion()
 */
public class InvalidSuggestionException extends UMRateException {

    public InvalidSuggestionException() {
        super("Pick a section and write a name of 2 to 80 characters");
    }

    public InvalidSuggestionException(String message) {
        super(message);
    }
}
