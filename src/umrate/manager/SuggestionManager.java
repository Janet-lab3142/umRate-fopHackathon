package umrate.manager;

import umrate.exception.DuplicateSuggestionException;
import umrate.exception.InvalidSuggestionException;
import umrate.exception.StorageFullException;
import umrate.exception.TooManySuggestionsException;
import umrate.exception.UnauthorizedActionException;
import umrate.model.Suggestion;
import umrate.model.User;

/**
 * R17: keeps every suggestion in a plain array + counter (no ArrayList).
 * Rules: only signed-in students (ApiServer checks), not already listed, not already suggested by the same student,
 * at most MAX_WAITING_PER_STUDENT waiting per student. The same thing asked by another student = one more supporter.
 * Owner: Member B.
 */
public class SuggestionManager {

    public static final int MAX_SUGGESTIONS = 500;
    public static final int MAX_WAITING_PER_STUDENT = 3;

    private Suggestion[] suggestions = new Suggestion[MAX_SUGGESTIONS];
    private int suggestionCount = 0;

    /** Used by FileHandler at start-up. */
    public void addLoaded(Suggestion s) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoaded");
    }

    /**
     * Order of checks:
     * 1. category / name valid                                    -> InvalidSuggestionException
     * 2. items.search(name) finds the same name or course code    -> DuplicateSuggestionException ("already listed")
     * 3. a WAITING suggestion with the same category + name, and
     *    this student already supports it                         -> DuplicateSuggestionException ("already suggested")
     * 4. this student already has MAX_WAITING_PER_STUDENT waiting  -> TooManySuggestionsException
     * 5. same one exists -> addSupporter(); otherwise create a new Suggestion with nextId()
     * Returns the suggestion that was created or joined.
     */
    public Suggestion addSuggestion(User student, String category, String name, String details, String date, ItemManager items)
            throws InvalidSuggestionException, DuplicateSuggestionException, TooManySuggestionsException, StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addSuggestion");
    }

    /** WAITING suggestions, most supporters first (write the sort yourself). */
    public Suggestion[] listWaiting() {
        // TODO Member B
        throw new UnsupportedOperationException("TODO listWaiting");
    }

    /** Every suggestion this student sent or supported, for the "Your suggestions" list. */
    public Suggestion[] listByStudent(String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO listByStudent");
    }

    public int countWaiting(String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO countWaiting");
    }

    /** Moderator pressed Add and created the item: link it. actor must canManage(). */
    public void markAdded(String suggestionId, String itemId, User actor) throws UnauthorizedActionException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO markAdded");
    }

    /** Moderator pressed Not added with a reason: Already listed, Not at UM, Not appropriate, Not enough detail. */
    public void reject(String suggestionId, String reason, User actor) throws UnauthorizedActionException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO reject");
    }

    /** SG001, SG002, ... */
    public String nextId() {
        // TODO Member B
        throw new UnsupportedOperationException("TODO nextId");
    }

    public Suggestion[] getSuggestions() {
        return suggestions;
    }

    public int getSuggestionCount() {
        return suggestionCount;
    }
}
