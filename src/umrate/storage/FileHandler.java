package umrate.storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

import umrate.exception.DataFileException;
import umrate.exception.InvalidRatingException;
import umrate.exception.InvalidSuggestionException;
import umrate.exception.PhotoNotFoundException;
import umrate.exception.StorageFullException;
import umrate.exception.UMRateException;
import umrate.manager.ItemManager;
import umrate.manager.ReviewManager;
import umrate.manager.SuggestionManager;
import umrate.manager.UserManager;
import umrate.model.Admin;
import umrate.model.Cafe;
import umrate.model.Course;
import umrate.model.RateableItem;
import umrate.model.Review;
import umrate.model.Student;
import umrate.model.StudentParty;
import umrate.model.StudySpot;
import umrate.model.Suggestion;
import umrate.model.User;

/**
 * Reads and writes every text file in data/.
 * Each record uses one line, and every save rewrites the complete file.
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
    public static final String SUGGESTIONS = DATA_DIR + "suggestions.txt";
    public static final String CONFIG = DATA_DIR + "config.txt";
    public static final String PHOTOS_DIR = DATA_DIR + "photos/";
    public static final String DETAILS = DATA_DIR + "details.txt";

    // ---------- users.txt: ROLE|matricNo|name|passwordHash ----------

    public void loadUsers(UserManager users) throws IOException {
        String[] lines = readLines(USERS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            try {
                users.addLoaded(parseUser(lines[i], i + 1));
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    /** STUDENT -> Student; ADMIN -> Admin. */
    public User parseUser(String line, int lineNumber) throws DataFileException {
        String[] fields = line.split("\\|", -1);

        if (fields.length != 4 && fields.length != 5) {
            throw dataError(USERS, lineNumber, "expected 4 or 5 fields");
        }

        String role = fields[0].trim().toUpperCase();
        String matricNo = fields[1].trim();

        if (!UserManager.isValidMatric(matricNo)) {
            throw dataError(USERS, lineNumber, "matric number must contain exactly 8 digits");
        }

        User user = null;
        if ("STUDENT".equals(role)) {
            user = new Student(matricNo, fields[2], fields[3]);
        } else if ("ADMIN".equals(role)) {
            user = new Admin(matricNo, fields[2], fields[3]);
        }
        if (user != null) {
            if (fields.length == 5) {
                user.setEmail(fields[4]);   // the optional 5th field
            }
            return user;
        }

        throw dataError(USERS, lineNumber, "unknown user role: " + fields[0]);
    }

    public void saveUsers(UserManager users) throws IOException {
        User[] records = users.getUsers();
        ensureParentDirectory(USERS);

        try (BufferedWriter writer = newWriter(USERS)) {
            for (int i = 0; i < users.getUserCount(); i++) {
                if (records[i] != null) {
                    writer.write(records[i].toFileLine());
                    writer.newLine();
                }
            }
        }
    }

    // ---------- items.txt: category-specific fields ----------

    public void loadItems(ItemManager items) throws IOException {
        String[] lines = readLines(ITEMS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            try {
                items.addLoaded(parseItem(lines[i], i + 1));
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    /** The first field selects the item subclass. */
    public RateableItem parseItem(String line, int lineNumber) throws DataFileException {
        String[] fields = line.split("\\|", -1);
        String category = fields[0].trim().toUpperCase();

        try {
            if ("COURSE".equals(category)) {
                if (fields.length != 7) {
                    throw dataError(ITEMS, lineNumber, "COURSE requires 7 fields");
                }

                int credits = Integer.parseInt(fields[6].trim());
                return new Course(
                        fields[1], fields[2], fields[3],
                        fields[4], fields[5], credits
                );
            }

            if ("CAFE".equals(category)) {
                if (fields.length != 5) {
                    throw dataError(ITEMS, lineNumber, "CAFE requires 5 fields");
                }
                return new Cafe(fields[1], fields[2], fields[3], fields[4]);
            }

            if ("STUDYSPOT".equals(category)) {
                if (fields.length != 5) {
                    throw dataError(ITEMS, lineNumber, "STUDYSPOT requires 5 fields");
                }
                return new StudySpot(fields[1], fields[2], fields[3], fields[4]);
            }

            if ("PARTY".equals(category)) {
                if (fields.length != 4) {
                    throw dataError(ITEMS, lineNumber, "PARTY requires 4 fields");
                }
                return new StudentParty(fields[1], fields[2], fields[3]);
            }
        } catch (NumberFormatException e) {
            throw dataError(ITEMS, lineNumber, "invalid number in item record");
        }

        throw dataError(ITEMS, lineNumber, "unknown item category: " + fields[0]);
    }

    public void saveItems(ItemManager items) throws IOException {
        RateableItem[] records = items.getItems();
        ensureParentDirectory(ITEMS);

        try (BufferedWriter writer = newWriter(ITEMS)) {
            for (int i = 0; i < items.getItemCount(); i++) {
                if (records[i] != null) {
                    writer.write(records[i].toFileLine());
                    writer.newLine();
                }
            }
        }
    }

    // ---------- details.txt: itemId|PHOTO|key, itemId|FACT|label|value, itemId|TAG|tag ----------

    /** Call after loadItems: adds each item's photo, facts (price, opening hours ...) and tags (aircon, late ...). */
    public void loadDetails(ItemManager items) throws IOException {
        String[] lines = readLines(DETAILS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }
            String[] fields = lines[i].split("\\|", -1);
            try {
                if (fields.length < 3) {
                    throw dataError(DETAILS, i + 1, "expected at least 3 fields");
                }
                RateableItem item = items.findById(fields[0].trim());
                String kind = fields[1].trim().toUpperCase();

                if ("PHOTO".equals(kind)) {
                    item.setPhoto(fields[2]);
                } else if ("TAG".equals(kind)) {
                    item.addTag(fields[2]);
                } else if ("FACT".equals(kind) && fields.length == 4) {
                    item.addFact(fields[2], fields[3]);
                } else {
                    throw dataError(DETAILS, i + 1, "unknown detail line");
                }
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    public void saveDetails(ItemManager items) throws IOException {
        RateableItem[] records = items.getItems();
        ensureParentDirectory(DETAILS);

        try (BufferedWriter writer = newWriter(DETAILS)) {
            for (int i = 0; i < items.getItemCount(); i++) {
                RateableItem item = records[i];
                if (item == null) {
                    continue;
                }
                if (!item.getPhoto().isEmpty()) {
                    writer.write(item.getId() + "|PHOTO|" + safeField(item.getPhoto()));
                    writer.newLine();
                }
                for (int f = 0; f < item.getFactCount(); f++) {
                    writer.write(item.getId() + "|FACT|" + safeField(item.getFactKeys()[f]) + "|"
                            + safeField(item.getFactValues()[f]));
                    writer.newLine();
                }
                for (int t = 0; t < item.getTagCount(); t++) {
                    writer.write(item.getId() + "|TAG|" + safeField(item.getTags()[t]));
                    writer.newLine();
                }
            }
        }
    }

    // ---------- reviews.txt: id|itemId|matricNo|semester|s1|s2|s3|s4|status|date|photoFile|comment ----------

    public void loadReviews(ReviewManager reviews) throws IOException {
        String[] lines = readLines(REVIEWS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            try {
                reviews.addLoaded(parseReview(lines[i], i + 1));
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    /** Split with a limit of 12 so the comment stays in the final field. */
    public Review parseReview(String line, int lineNumber) throws DataFileException {
        String[] fields = line.split("\\|", 12);

        if (fields.length != 12) {
            throw dataError(REVIEWS, lineNumber, "expected 12 fields");
        }
        if (!UserManager.isValidMatric(fields[2])) {
            throw dataError(REVIEWS, lineNumber, "matric number must contain exactly 8 digits");
        }

        String status = fields[8].trim().toUpperCase();
        if (!Review.VISIBLE.equals(status) && !Review.FLAGGED.equals(status)) {
            throw dataError(REVIEWS, lineNumber, "unknown review status: " + fields[8]);
        }

        try {
            int[] scores = new int[4];
            for (int i = 0; i < scores.length; i++) {
                scores[i] = Integer.parseInt(fields[4 + i].trim());
            }

            return new Review(
                    fields[0],
                    fields[1],
                    fields[2],
                    fields[3],
                    scores,
                    status,
                    fields[9],
                    fields[10],
                    fields[11]
            );
        } catch (NumberFormatException e) {
            throw dataError(REVIEWS, lineNumber, "invalid score number");
        } catch (InvalidRatingException e) {
            throw dataError(REVIEWS, lineNumber, e.getMessage());
        }
    }

    public void saveReviews(ReviewManager reviews) throws IOException {
        Review[] records = reviews.getReviews();
        ensureParentDirectory(REVIEWS);

        try (BufferedWriter writer = newWriter(REVIEWS)) {
            for (int i = 0; i < reviews.getReviewCount(); i++) {
                if (records[i] != null) {
                    writer.write(records[i].toFileLine());
                    writer.newLine();
                }
            }
        }
    }

    // ---------- votes.txt: reviewId|matricNo ----------

    public void loadVotes(ReviewManager reviews) throws IOException {
        String[] lines = readLines(VOTES);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            String[] fields = lines[i].split("\\|", -1);
            if (fields.length != 2) {
                printWarning(dataError(VOTES, i + 1, "expected 2 fields"));
                continue;
            }
            if (!UserManager.isValidMatric(fields[1])) {
                printWarning(dataError(VOTES, i + 1, "matric number must contain exactly 8 digits"));
                continue;
            }

            try {
                reviews.addLoadedVote(fields[0], fields[1]);
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    public void saveVotes(ReviewManager reviews) throws IOException {
        String[] reviewIds = reviews.getVoteReviewIds();
        String[] matrics = reviews.getVoteMatrics();
        int count = reviews.getVoteCount();

        ensureParentDirectory(VOTES);
        try (BufferedWriter writer = newWriter(VOTES)) {
            for (int i = 0; i < count; i++) {
                writer.write(safeField(reviewIds[i]) + "|" + safeField(matrics[i]));
                writer.newLine();
            }
        }
    }

    // ---------- reports.txt: reviewId|matricNo|reason ----------

    public void loadReports(ReviewManager reviews) throws IOException {
        String[] lines = readLines(REPORTS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            String[] fields = lines[i].split("\\|", 3);
            if (fields.length != 3) {
                printWarning(dataError(REPORTS, i + 1, "expected 3 fields"));
                continue;
            }
            if (!UserManager.isValidMatric(fields[1])) {
                printWarning(dataError(REPORTS, i + 1, "matric number must contain exactly 8 digits"));
                continue;
            }

            try {
                reviews.addLoadedReport(fields[0], fields[1], fields[2]);
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    public void saveReports(ReviewManager reviews) throws IOException {
        String[] reviewIds = reviews.getReportReviewIds();
        String[] matrics = reviews.getReportMatrics();
        String[] reasons = reviews.getReportReasons();
        int count = reviews.getReportCount();

        ensureParentDirectory(REPORTS);
        try (BufferedWriter writer = newWriter(REPORTS)) {
            for (int i = 0; i < count; i++) {
                writer.write(safeField(reviewIds[i]) + "|"
                        + safeField(matrics[i]) + "|"
                        + safeField(reasons[i]));
                writer.newLine();
            }
        }
    }

    // ---------- suggestions.txt: id|category|name|status|date|itemId|reason|supporters|details ----------

    public void loadSuggestions(SuggestionManager suggestions) throws IOException {
        String[] lines = readLines(SUGGESTIONS);

        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) {
                continue;
            }

            try {
                suggestions.addLoaded(parseSuggestion(lines[i], i + 1));
            } catch (UMRateException e) {
                printWarning(e);
            }
        }
    }

    /** Split with a limit of 9 so details stay in the final field. */
    public Suggestion parseSuggestion(String line, int lineNumber) throws DataFileException {
        String[] fields = line.split("\\|", 9);

        if (fields.length != 9) {
            throw dataError(SUGGESTIONS, lineNumber, "expected 9 fields");
        }

        String category = fields[1].trim().toUpperCase();
        if (!isValidCategory(category)) {
            throw dataError(SUGGESTIONS, lineNumber, "unknown suggestion category");
        }

        String[] supporters = fields[7].split(";", -1);
        String firstSupporter = supporters.length == 0 ? "" : supporters[0].trim();

        if (!firstSupporter.isEmpty() && !UserManager.isValidMatric(firstSupporter)) {
            throw dataError(SUGGESTIONS, lineNumber, "invalid supporter matric number");
        }

        try {
            Suggestion suggestion = new Suggestion(
                    fields[0],
                    category,
                    fields[2],
                    fields[8],
                    fields[4],
                    firstSupporter
            );

            for (int i = 1; i < supporters.length; i++) {
                String matricNo = supporters[i].trim();
                if (matricNo.isEmpty()) {
                    continue;
                }
                if (!UserManager.isValidMatric(matricNo)) {
                    throw dataError(SUGGESTIONS, lineNumber, "invalid supporter matric number");
                }
                if (!suggestion.addSupporter(matricNo)) {
                    throw dataError(SUGGESTIONS, lineNumber, "duplicate or excessive supporters");
                }
            }

            String status = fields[3].trim().toUpperCase();
            if (Suggestion.WAITING.equals(status)) {
                if (!fields[5].isEmpty() || !fields[6].isEmpty()) {
                    throw dataError(SUGGESTIONS, lineNumber, "WAITING record has result fields");
                }
            } else if (Suggestion.ADDED.equals(status)) {
                if (fields[5].trim().isEmpty()) {
                    throw dataError(SUGGESTIONS, lineNumber, "ADDED record is missing itemId");
                }
                suggestion.markAdded(fields[5]);
            } else if (Suggestion.REJECTED.equals(status)) {
                if (fields[6].trim().isEmpty()) {
                    throw dataError(SUGGESTIONS, lineNumber, "REJECTED record is missing reason");
                }
                suggestion.markRejected(fields[6]);
            } else {
                throw dataError(SUGGESTIONS, lineNumber, "unknown suggestion status");
            }

            return suggestion;
        } catch (InvalidSuggestionException e) {
            throw dataError(SUGGESTIONS, lineNumber, e.getMessage());
        }
    }

    public void saveSuggestions(SuggestionManager suggestions) throws IOException {
        Suggestion[] records = suggestions.getSuggestions();
        ensureParentDirectory(SUGGESTIONS);

        try (BufferedWriter writer = newWriter(SUGGESTIONS)) {
            for (int i = 0; i < suggestions.getSuggestionCount(); i++) {
                if (records[i] != null) {
                    writer.write(records[i].toFileLine());
                    writer.newLine();
                }
            }
        }
    }

    // ---------- summaries.txt: itemId|reviewCount|pros|cons|verdict ----------

    /** Returns the cached summary only when its review count still matches. */
    public String[] loadSummary(String itemId, int reviewCount) throws IOException {
        String[] lines = readLines(SUMMARIES);

        for (String line : lines) {
            if (line.trim().isEmpty()) {
                continue;
            }

            String[] fields = line.split("\\|", 5);
            if (fields.length != 5) {
                continue;
            }

            try {
                int savedCount = Integer.parseInt(fields[1].trim());
                if (fields[0].equals(itemId) && savedCount == reviewCount) {
                    return new String[] { fields[2], fields[3], fields[4] };
                }
            } catch (NumberFormatException e) {
                // Ignore malformed cache entries.
            }
        }
        return null;
    }

    /** Replaces this item's cached summary or adds a new entry. */
    public void saveSummary(String itemId, int reviewCount, String[] summary) throws IOException {
        if (itemId == null || summary == null || summary.length < 3) {
            throw new IllegalArgumentException("A summary needs an item ID and three parts");
        }

        String line = safeField(itemId) + "|" + reviewCount + "|"
                + safeField(summary[0]) + "|"
                + safeField(summary[1]) + "|"
                + safeField(summary[2]);

        replaceOrAppendRecord(SUMMARIES, '|', itemId, line);
    }

    // ---------- config.txt: key=value ----------

    /** Returns the saved value, or the provided default when the key is absent. */
    public String loadConfig(String key, String defaultValue) throws IOException {
        String[] lines = readLines(CONFIG);
        String prefix = key + "=";

        for (String line : lines) {
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length());
            }
        }
        return defaultValue;
    }

    /** Replaces a key's value or appends the key if it does not exist. */
    public void saveConfig(String key, String value) throws IOException {
        if (key == null || key.trim().isEmpty() || key.indexOf('=') >= 0) {
            throw new IllegalArgumentException("Invalid config key");
        }

        String safeValue = value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
        replaceOrAppendRecord(CONFIG, '=', key, key + "=" + safeValue);
    }

    // ---------- photos/<reviewId>.txt: Base64 text ----------

    public void savePhoto(String reviewId, String base64) throws IOException {
        String fileName = safePhotoFileName(reviewId);
        Path path = Paths.get(PHOTOS_DIR, fileName);

        Files.createDirectories(path.getParent());
        Files.write(
                path,
                (base64 == null ? "" : base64).getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
    }

    public String loadPhoto(String reviewId)
            throws IOException, PhotoNotFoundException {
        String fileName = safePhotoFileName(reviewId);
        Path path = Paths.get(PHOTOS_DIR, fileName);

        if (!Files.exists(path)) {
            throw new PhotoNotFoundException("Photo file missing: " + fileName);
        }
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    // ---------- Shared helpers ----------

    private String[] readLines(String fileName) throws IOException {
        Path path = Paths.get(fileName);
        if (!Files.exists(path)) {
            return new String[0];
        }

        // Grow a plain array while reading; no collection is used.
        String[] lines = new String[32];
        int count = 0;

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (count == lines.length) {
                    String[] larger = new String[lines.length * 2];
                    System.arraycopy(lines, 0, larger, 0, lines.length);
                    lines = larger;
                }
                lines[count++] = line;
            }
        }

        String[] result = new String[count];
        System.arraycopy(lines, 0, result, 0, count);
        return result;
    }

    private BufferedWriter newWriter(String fileName) throws IOException {
        return Files.newBufferedWriter(
                Paths.get(fileName),
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
        );
    }

    private void ensureParentDirectory(String fileName) throws IOException {
        Path parent = Paths.get(fileName).getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
    }

    private void replaceOrAppendRecord(String fileName, char separator, String key, String replacement)
            throws IOException {
        String[] oldLines = readLines(fileName);
        Path target = Paths.get(fileName);
        ensureParentDirectory(fileName);

        Path temp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        boolean replaced = false;

        try (BufferedWriter writer = Files.newBufferedWriter(
                temp,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
            for (String oldLine : oldLines) {
                int separatorIndex = oldLine.indexOf(separator);
                String oldKey = separatorIndex < 0
                        ? oldLine
                        : oldLine.substring(0, separatorIndex);

                if (oldKey.equals(key)) {
                    if (!replaced) {
                        writer.write(replacement);
                        writer.newLine();
                        replaced = true;
                    }
                } else {
                    writer.write(oldLine);
                    writer.newLine();
                }
            }

            if (!replaced) {
                writer.write(replacement);
                writer.newLine();
            }
        }

        try {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String safeField(String value) {
        // Replace separators and line breaks so one field cannot create extra records.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }

    private static String safePhotoFileName(String reviewId) {
        // Allow only review IDs such as R0001 in photo file paths.
        if (reviewId == null || !reviewId.matches("R[0-9]+")) {
            throw new IllegalArgumentException("Invalid review ID");
        }
        return reviewId + ".txt";
    }

    private static boolean isValidCategory(String category) {
        return "COURSE".equals(category)
                || "CAFE".equals(category)
                || "STUDYSPOT".equals(category)
                || "PARTY".equals(category);
    }

    private static DataFileException dataError(String fileName, int lineNumber, String problem) {
        return new DataFileException(fileName, lineNumber, problem);
    }

    private static void printWarning(UMRateException exception) {
        // Skip one invalid record without stopping startup loading.
        System.err.println("Warning: " + exception.getMessage());
    }
}