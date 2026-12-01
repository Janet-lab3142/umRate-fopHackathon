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
        // A suggestion needs a category and a name within the allowed length.
        String cleanCategory = category == null ? "" : category.trim().toUpperCase();
        String cleanName = normalizeSpaces(name);

        if (cleanCategory.isEmpty()
                || cleanName.length() < MIN_NAME
                || cleanName.length() > MAX_NAME) {
            throw new InvalidSuggestionException();
        }

        this.id = id;
        this.category = cleanCategory;
        this.name = cleanName;
        this.date = date == null ? "" : date;
        this.details = limitDetails(details);
        this.status = WAITING;
        this.itemId = "";
        this.reason = "";

        // The student who created the suggestion is its first supporter.
        addSupporter(firstMatric);
    }

    /** Adds a student who asks for the same thing. Returns false when they are already in the list. */
    public boolean addSupporter(String matricNo) {
        // Reject empty matric numbers and duplicate supporters.
        if (matricNo == null || matricNo.trim().isEmpty() || hasSupporter(matricNo)) {
            return false;
        }
        if (supporterCount >= MAX_SUPPORTERS) {
            return false;
        }

        supporters[supporterCount] = matricNo.trim();
        supporterCount++;
        return true;
    }

    public boolean hasSupporter(String matricNo) {
        // Search only the populated part of the supporters array.
        if (matricNo == null) {
            return false;
        }

        String target = matricNo.trim();
        for (int i = 0; i < supporterCount; i++) {
            if (supporters[i].equals(target)) {
                return true;
            }
        }
        return false;
    }

    public void markAdded(String newItemId) {
        // Link the suggestion to the newly created catalogue item.
        status = ADDED;
        itemId = newItemId == null ? "" : newItemId;
        reason = "";
    }

    public void markRejected(String why) {
        // Save the moderator's reason for rejecting the suggestion.
        status = REJECTED;
        reason = why == null ? "" : why.trim();
        itemId = "";
    }

    /** One line for suggestions.txt, supporters joined with ";" and details last. */
    public String toFileLine() {
        // Join supporters in the format expected by FileHandler.
        String supporterField = "";
        for (int i = 0; i < supporterCount; i++) {
            if (i > 0) {
                supporterField += ";";
            }
            supporterField += supporters[i];
        }

        // Keep details as the last field and write exactly one suggestion per line.
        return safeField(id) + "|"
                + safeField(category) + "|"
                + safeField(name) + "|"
                + safeField(status) + "|"
                + safeField(date) + "|"
                + safeField(itemId) + "|"
                + safeField(reason) + "|"
                + safeField(supporterField) + "|"
                + safeField(details);
    }

    private static String normalizeSpaces(String value) {
        // Trim the name and collapse repeated whitespace.
        if (value == null) {
            return "";
        }

        String trimmed = value.trim();
        StringBuilder result = new StringBuilder(trimmed.length());
        boolean previousWasSpace = false;

        for (int i = 0; i < trimmed.length(); i++) {
            char ch = trimmed.charAt(i);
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

    private static String limitDetails(String value) {
        // Keep optional details within the maximum allowed length.
        if (value == null) {
            return "";
        }

        String trimmed = value.trim();
        if (trimmed.length() > MAX_DETAILS) {
            return trimmed.substring(0, MAX_DETAILS);
        }
        return trimmed;
    }

    private static String safeField(String value) {
        // Replace file separators and line breaks so one suggestion stays on one line.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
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
