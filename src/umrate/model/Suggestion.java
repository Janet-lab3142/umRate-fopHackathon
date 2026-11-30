package umrate.model;

import umrate.exception.InvalidSuggestionException;

/**
 * R17: a course or place a student could not find and asked the moderators to add.
 * Several students can ask for the same thing; each one is added to supporters[] (no duplicates).
 * Line in suggestions.txt (details is the LAST field, because it may contain anything):
 * id|category|name|status|date|itemId|reason|supporters|details
 * SG001|COURSE|WIA2005 Algorithm Design and Analysis|WAITING|2026-11-27|||U2100011;U2100187|FSKTM, Software Engineering, Year 2
 * itemId is filled when a moderator adds it (status ADDED); reason when it is not added (status REJECTED).
 * Owner: Member A.
 */
public class Suggestion {

    public static final String WAITING = "WAITING";
    public static final String ADDED = "ADDED";
    public static final String REJECTED = "REJECTED";
    public static final int MIN_NAME = 2;
    public static final int MAX_NAME = 80;
    public static final int MAX_DETAILS = 200;
    public static final int MAX_SUPPORTERS = 100;

    private String id;            // SG001
    private String category;      // COURSE, CAFE, STUDYSPOT or PARTY (same words as items.txt)
    private String name;
    private String details;       // "" when the student left it empty
    private String status;        // WAITING, ADDED or REJECTED
    private String date;          // 2026-11-27
    private String itemId;        // "" until ADDED
    private String reason;        // "" unless REJECTED
    private String[] supporters = new String[MAX_SUPPORTERS];   // matric numbers; supporters[0] sent it first
    private int supporterCount = 0;

    /** Throws InvalidSuggestionException when category is empty or name is not MIN_NAME..MAX_NAME characters. */
    public Suggestion(String id, String category, String name, String details, String date, String firstMatric)
            throws InvalidSuggestionException {
        // TODO Member A: check category + name, cut details to MAX_DETAILS, status = WAITING, add firstMatric as supporter
        throw new UnsupportedOperationException("TODO Suggestion constructor");
    }

    /** Adds a student who asks for the same thing. Returns false when they are already in the list. */
    public boolean addSupporter(String matricNo) {
        // TODO Member A: loop over supporters[0..supporterCount-1]; no java.util
        throw new UnsupportedOperationException("TODO addSupporter");
    }

    public boolean hasSupporter(String matricNo) {
        // TODO Member A
        throw new UnsupportedOperationException("TODO hasSupporter");
    }

    public void markAdded(String newItemId) {
        // TODO Member A: status = ADDED, itemId = newItemId
        throw new UnsupportedOperationException("TODO markAdded");
    }

    public void markRejected(String why) {
        // TODO Member A: status = REJECTED, reason = why
        throw new UnsupportedOperationException("TODO markRejected");
    }

    /** One line for suggestions.txt, supporters joined with ";" and details last. */
    public String toFileLine() {
        // TODO Member A
        throw new UnsupportedOperationException("TODO toFileLine");
    }

    public String getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getDetails() {
        return details;
    }

    public String getStatus() {
        return status;
    }

    public String getDate() {
        return date;
    }

    public String getItemId() {
        return itemId;
    }

    public String getReason() {
        return reason;
    }

    public int getSupporterCount() {
        return supporterCount;
    }
}
