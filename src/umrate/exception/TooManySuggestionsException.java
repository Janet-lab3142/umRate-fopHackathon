package umrate.exception;

/**
 * Thrown when: the student already has SuggestionManager.MAX_WAITING_PER_STUDENT suggestions waiting (R17).
 * Thrown in: SuggestionManager.addSuggestion()
 */
public class TooManySuggestionsException extends UMRateException {

    public TooManySuggestionsException() {
        super("You have 3 suggestions waiting. Send another once a moderator has checked one");
    }

    public TooManySuggestionsException(String message) {
        super(message);
    }
}
