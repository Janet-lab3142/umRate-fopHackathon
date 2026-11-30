package umrate.storage;

import java.io.IOException;

import umrate.exception.DataFileException;
import umrate.manager.ItemManager;
import umrate.manager.ReviewManager;
import umrate.manager.SuggestionManager;
import umrate.manager.UserManager;
import umrate.model.RateableItem;
import umrate.model.Review;
import umrate.model.Suggestion;
import umrate.model.User;

/**
 * Reads and writes every txt file in data/ (spec section 8).
 * Rules: one record per line, fields separated by |. Load everything into the arrays at start-up;
 * after every add / edit / delete, rewrite the WHOLE file.
 * A malformed line throws DataFileException inside the loader, which prints a warning and skips that line.
 * Use java.io / java.nio.file only. No java.util collections.
 * Owner: Member A.
 */
public class FileHandler {

    public static final String DATA_DIR = "data/";
    public static final String USERS = DATA_DIR + "users.txt";
    public static final String ITEMS = DATA_DIR + "items.txt";
    public static final String REVIEWS = DATA_DIR + "reviews.txt";
    public static final String VOTES = DATA_DIR + "votes.txt";
    public static final String REPORTS = DATA_DIR + "reports.txt";
    public static final String SUMMARIES = DATA_DIR + "summaries.txt";
    public static final String SUGGESTIONS = DATA_DIR + "suggestions.txt";   // R17
    public static final String CONFIG = DATA_DIR + "config.txt";
    public static final String PHOTOS_DIR = DATA_DIR + "photos/";   // R14 only

    // ---------- users.txt: ROLE|matricNo|name|passwordHash ----------

    public void loadUsers(UserManager users) throws IOException {
        // TODO Member A: for each line, try { users.addLoaded(parseUser(line, n)); } catch (UMRateException e) { print warning }
        throw new UnsupportedOperationException("TODO loadUsers");
    }

    /** STUDENT -> new Student(...), ADMIN -> new Admin(...). */
    public User parseUser(String line, int lineNumber) throws DataFileException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO parseUser");
    }

    public void saveUsers(UserManager users) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveUsers");
    }

    // ---------- items.txt: CATEGORY|id|... (extra fields depend on the subclass) ----------

    public void loadItems(ItemManager items) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadItems");
    }

    /** The first field decides which subclass to create: COURSE / CAFE / STUDYSPOT / PARTY. */
    public RateableItem parseItem(String line, int lineNumber) throws DataFileException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO parseItem");
    }

    /** Calls toFileLine() on each item, so every subclass writes its own format (polymorphism). */
    public void saveItems(ItemManager items) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveItems");
    }

    // ---------- reviews.txt: id|itemId|matricNo|semester|s1|s2|s3|s4|status|date|photoFile|comment ----------

    public void loadReviews(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadReviews");
    }

    /** Split with a limit of 12 so a comment can never be cut in two. */
    public Review parseReview(String line, int lineNumber) throws DataFileException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO parseReview");
    }

    public void saveReviews(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveReviews");
    }

    // ---------- votes.txt: reviewId|matricNo (R13) ----------

    public void loadVotes(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadVotes");
    }

    public void saveVotes(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveVotes");
    }

    // ---------- reports.txt: reviewId|matricNo|reason (R15) ----------

    public void loadReports(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadReports");
    }

    public void saveReports(ReviewManager reviews) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveReports");
    }

    // ---------- suggestions.txt: id|category|name|status|date|itemId|reason|supporters|details (R17) ----------

    public void loadSuggestions(SuggestionManager suggestions) throws IOException {
        // TODO Member A: same pattern as loadUsers; a missing file just means no suggestions yet
        throw new UnsupportedOperationException("TODO loadSuggestions");
    }

    /** Split with a limit of 9 so details can never be cut in two; supporters are split on ";". */
    public Suggestion parseSuggestion(String line, int lineNumber) throws DataFileException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO parseSuggestion");
    }

    public void saveSuggestions(SuggestionManager suggestions) throws IOException {
        // TODO Member A: one toFileLine() per suggestion
        throw new UnsupportedOperationException("TODO saveSuggestions");
    }

    // ---------- summaries.txt: itemId|reviewCount|pros|cons|verdict (AI cache) ----------

    /** Returns {pros, cons, verdict}, or null when there is no cached summary for this review count. */
    public String[] loadSummary(String itemId, int reviewCount) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadSummary");
    }

    /** Replace this item's line (or add it) and rewrite the file. */
    public void saveSummary(String itemId, int reviewCount, String[] summary) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveSummary");
    }

    // ---------- config.txt: key=value ----------

    /** Returns the value, or defaultValue when the key is missing, e.g. currentSemester=2026/2027-S1. */
    public String loadConfig(String key, String defaultValue) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO loadConfig");
    }

    public void saveConfig(String key, String value) throws IOException {
        // TODO Member A
        throw new UnsupportedOperationException("TODO saveConfig");
    }

    // ---------- photos/<reviewId>.txt: Base64 text (R14, stretch goal) ----------

    public void savePhoto(String reviewId, String base64) throws IOException {
        // TODO Member A (only if R14 is approved by the lecturer)
        throw new UnsupportedOperationException("TODO savePhoto");
    }

    public String loadPhoto(String reviewId) throws IOException {
        // TODO Member A (only if R14 is approved by the lecturer)
        throw new UnsupportedOperationException("TODO loadPhoto");
    }
}
