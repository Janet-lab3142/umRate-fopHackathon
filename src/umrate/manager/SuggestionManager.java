package umrate.manager;

import umrate.exception.DuplicateSuggestionException;
import umrate.exception.InvalidSuggestionException;
import umrate.exception.StorageFullException;
import umrate.exception.TooManySuggestionsException;
import umrate.exception.UnauthorizedActionException;
import umrate.model.Course;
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
    public void addLoaded(Suggestion suggestion) throws StorageFullException {
        if (suggestion == null) {
            return;
        }
        if (suggestionCount >= MAX_SUGGESTIONS) {
            throw new StorageFullException("Suggestion storage is full");
        }

        suggestions[suggestionCount] = suggestion;
        suggestionCount++;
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
        if (student == null) {
            throw new InvalidSuggestionException("A signed-in student is required");
        }

        String normalizedCategory = normalizeCategory(category);
        String normalizedName = normalizeName(name);

        if (normalizedCategory == null || normalizedName.length() < Suggestion.MIN_NAME
                || normalizedName.length() > Suggestion.MAX_NAME) {
            throw new InvalidSuggestionException();
        }
        // 1. Reject an exact name or course-code match already in the catalogue.
        if (items != null && matchesListedItem(items, normalizedName)) {
            throw new DuplicateSuggestionException("This item is already listed");
        }

        // 2. Check whether this student already supports the same waiting suggestion.
        Suggestion matching = null;
        for (int i = 0; i < suggestionCount; i++) {
            Suggestion existing = suggestions[i];
            if (Suggestion.WAITING.equals(existing.getStatus())
                    && existing.getCategory().equalsIgnoreCase(normalizedCategory)
                    && normalizeName(existing.getName()).equals(normalizedName)) {
                matching = existing;
                if (existing.hasSupporter(student.getMatricNo())) {
                    throw new DuplicateSuggestionException("You already suggested this item");
                }
                break;
            }
        }

        // 3. Enforce the per-student waiting limit before creating or joining.
        if (countWaiting(student.getMatricNo()) >= MAX_WAITING_PER_STUDENT) {
            throw new TooManySuggestionsException();
        }

        if (matching != null) {
            if (!matching.addSupporter(student.getMatricNo())) {
                throw new DuplicateSuggestionException("You already suggested this item");
            }
            return matching;
        }

        if (suggestionCount >= MAX_SUGGESTIONS) {
            throw new StorageFullException("Suggestion storage is full");
        }

        Suggestion created = new Suggestion(
                nextId(),
                normalizedCategory,
                name.trim(),   // keep the student's own capitals; normalizedName is only for matching
                details == null ? "" : details.trim(),
                date,
                student.getMatricNo()
        );

        suggestions[suggestionCount] = created;
        suggestionCount++;
        return created;
    }



    /** WAITING suggestions, most supporters first (write the sort yourself). */
    public Suggestion[] listWaiting() {
        int count = 0;
        for (int i = 0; i < suggestionCount; i++) {
            if (Suggestion.WAITING.equals(suggestions[i].getStatus())) {
                count++;
            }
        }

        Suggestion[] result = new Suggestion[count];
        int out = 0;
        for (int i = 0; i < suggestionCount; i++) {
            if (Suggestion.WAITING.equals(suggestions[i].getStatus())) {
                result[out++] = suggestions[i];
            }
        }

        // Stable bubble sort: larger supporter counts first.
        for (int i = 0; i < result.length - 1; i++) {
            for (int j = 0; j < result.length - 1 - i; j++) {
                if (result[j + 1].getSupporterCount() > result[j].getSupporterCount()) {
                    Suggestion temp = result[j];
                    result[j] = result[j + 1];
                    result[j + 1] = temp;
                }
            }
        }
        return result;
    }


    /** Every suggestion this student sent or supported, for the "Your suggestions" list. */
    public Suggestion[] listByStudent(String matricNo) {
        if (matricNo == null) {
            return new Suggestion[0];
        }

        int count = 0;
        for (int i = 0; i < suggestionCount; i++) {
            if (suggestions[i].hasSupporter(matricNo)) {
                count++;
            }
        }

        Suggestion[] result = new Suggestion[count];
        int out = 0;
        for (int i = 0; i < suggestionCount; i++) {
            if (suggestions[i].hasSupporter(matricNo)) {
                result[out++] = suggestions[i];
            }
        }
        return result;
    }

    public int countWaiting(String matricNo) {
        if (matricNo == null) {
            return 0;
        }

        int count = 0;
        for (int i = 0; i < suggestionCount; i++) {
            if (Suggestion.WAITING.equals(suggestions[i].getStatus())
                    && suggestions[i].hasSupporter(matricNo)) {
                count++;
            }
        }
        return count;
    }

    /** Moderator pressed Add and created the item: link it. actor must canManage(). */
    public void markAdded(String suggestionId, String itemId, User actor)
            throws UnauthorizedActionException {
        requireModerator(actor);

        if (itemId == null || itemId.trim().isEmpty()) {
            throw new IllegalArgumentException("Item ID is required");
        }

        int index = findSuggestionIndex(suggestionId);
        if (index >= 0 && Suggestion.WAITING.equals(suggestions[index].getStatus())) {
            suggestions[index].markAdded(itemId.trim());
        }
    }

    /** Moderator pressed Not added with a reason: Already listed, Not at UM, Not appropriate, Not enough detail. */
    public void reject(String suggestionId, String reason, User actor)
            throws UnauthorizedActionException, InvalidSuggestionException {
        requireModerator(actor);

        if (reason == null || reason.trim().isEmpty()) {
            throw new InvalidSuggestionException("Choose a reason for rejecting the suggestion");
        }

        int index = findSuggestionIndex(suggestionId);
        if (index >= 0 && Suggestion.WAITING.equals(suggestions[index].getStatus())) {
            suggestions[index].markRejected(reason.trim());
        }
    }

    /** SG001, SG002, ... */
    public String nextId() {
        int max = 0;
        for (int i = 0; i < suggestionCount; i++) {
            String id = suggestions[i].getId();
            if (id != null && id.length() > 2 && id.startsWith("SG")) {
                int number = parseSuffix(id, 2);
                if (number > max) {
                    max = number;
                }
            }
        }

        int next = max + 1;
        if (next < 10) {
            return "SG00" + next;
        }
        if (next < 100) {
            return "SG0" + next;
        }
        return "SG" + next;
    }

    private boolean matchesListedItem(ItemManager items, String normalizedName) {
        for (int i = 0; i < items.getItemCount(); i++) {
            if (items.getItems()[i] == null) {
                continue;
            }

            if (normalizeName(items.getItems()[i].getName()).equals(normalizedName)) {
                return true;
            }

            if (items.getItems()[i] instanceof Course) {
                Course course = (Course) items.getItems()[i];
                if (normalizeName(course.getCode()).equals(normalizedName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private int findSuggestionIndex(String suggestionId) {
        if (suggestionId == null) {
            return -1;
        }
        for (int i = 0; i < suggestionCount; i++) {
            if (suggestions[i].getId().equals(suggestionId)) {
                return i;
            }
        }
        return -1;
    }

    private static void requireModerator(User actor) throws UnauthorizedActionException {
        if (actor == null || !actor.canManage()) {
            throw new UnauthorizedActionException();
        }
    }

    private static String normalizeCategory(String category) {
        if (category == null) {
            return null;
        }

        String value = category.trim().toUpperCase();
        if ("COURSE".equals(value) || "CAFE".equals(value)
                || "STUDYSPOT".equals(value) || "PARTY".equals(value)) {
            return value;
        }
        return null;
    }

    /** Lowercase and collapse runs of whitespace so names compare consistently. */
    private static String normalizeName(String name) {
        if (name == null) {
            return "";
        }

        String value = name.trim().toLowerCase();
        StringBuilder result = new StringBuilder(value.length());
        boolean previousWasSpace = false;

        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (Character.isWhitespace(ch)) {
                if (!previousWasSpace) {
                    result.append(' ');
                }
                previousWasSpace = true;
            } else {
                result.append(ch);
                previousWasSpace = false;
            }
        }
        return result.toString();
    }

    private static int parseSuffix(String id, int start) {
        int number = 0;
        for (int i = start; i < id.length(); i++) {
            char ch = id.charAt(i);
            if (ch < '0' || ch > '9') {
                return 0;
            }
            number = number * 10 + (ch - '0');
        }
        return number;
    }

    public Suggestion[] getSuggestions() {
        return suggestions;
    }

    public int getSuggestionCount() {
        return suggestionCount;
    }
}
