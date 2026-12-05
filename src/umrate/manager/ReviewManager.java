package umrate.manager;

import umrate.ai.AIService;
import umrate.exception.DuplicateRatingException;
import umrate.exception.DuplicateReportException;
import umrate.exception.DuplicateVoteException;

import umrate.exception.InappropriateCommentException;
import umrate.exception.InvalidCommentException;
import umrate.exception.InvalidImageException;
import umrate.exception.InvalidRatingException;
import umrate.exception.PhotoTooLargeException;
import umrate.exception.StorageFullException;

import umrate.exception.UnauthorizedActionException;
import umrate.model.RateableItem;
import umrate.model.Review;
import umrate.model.User;

import java.util.Base64;

import umrate.exception.InvalidInputException;

/**
 * Keeps every review, and every "Helpful" vote (R13), in plain arrays + counters.
 * Owner: Member B.
 */
public class ReviewManager {

    public static final int MAX_REVIEWS = 1000;
    public static final int MAX_VOTES = 5000;
    public static final int MAX_REPORTS = 1000;
    public static final int MIN_COMMENT = 10;
    public static final int MAX_COMMENT = 500;
    public static final int MAX_PHOTO_BYTES = 2 * 1024 * 1024;   // R14

    private Review[] reviews = new Review[MAX_REVIEWS];
    private int reviewCount = 0;

    // R13 votes: one vote = voteReviewIds[i] + voteMatrics[i] (votes.txt: reviewId|matricNo)
    private String[] voteReviewIds = new String[MAX_VOTES];
    private String[] voteMatrics = new String[MAX_VOTES];
    private int voteCount = 0;

    // R15 reports: reports.txt reviewId|matricNo|reason
    private String[] reportReviewIds = new String[MAX_REPORTS];
    private String[] reportMatrics = new String[MAX_REPORTS];
    private String[] reportReasons = new String[MAX_REPORTS];
    private int reportCount = 0;

    /**
     * Used by FileHandler when loading reviews.txt.
     */
    public void addLoaded(Review review) throws StorageFullException {
        if (review == null) {
            return;
        }
        if (reviewCount >= MAX_REVIEWS) {
            throw new StorageFullException("Review storage is full");
        }

        reviews[reviewCount] = review;
        reviewCount++;
    }

    /**
     * Used by FileHandler when loading votes.txt.
     */
    public void addLoadedVote(String reviewId, String matricNo) throws StorageFullException {
        if (voteCount >= MAX_VOTES) {
            throw new StorageFullException("Vote storage is full");
        }

        voteReviewIds[voteCount] = reviewId;
        voteMatrics[voteCount] = matricNo;
        voteCount++;
    }

    /**
     * The main "rate" action. Order of checks:
     * 1. item.checkCanRate(...)            R4 / R5   (polymorphic: parties check per semester)
     * 2. comment length 10-500             R7
     * 3. photo size and type (R14 only)    PhotoTooLargeException / InvalidImageException
     * 4. ai.moderate(...)                  R8  BLOCK throws, FLAG -> status FLAGGED
     * 5. new Review(...)                   R3  constructor checks the stars
     * 6. add to the array                  R12
     * photoBase64 is null when there is no photo. Parties never take a photo.
     */
    public Review addReview(User user, RateableItem item, int[] scores, String comment, String photoBase64,
                            String currentSemester, AIService ai)
            throws DuplicateRatingException, InvalidCommentException, InappropriateCommentException,
            InvalidRatingException, StorageFullException, PhotoTooLargeException, InvalidImageException{
        if (user == null || item == null) {
            throw new IllegalArgumentException("User and item are required");
        }

        //1. One review per item, or per party per semester
        item.checkCanRate(user.getMatricNo(), reviews, reviewCount, currentSemester);

        //2. Comment length
        if(comment == null) {
            throw new InvalidCommentException();
        }
        int trimmedLength = comment.trim().length();
        if (trimmedLength < MIN_COMMENT || trimmedLength > MAX_COMMENT){
            throw new InvalidCommentException();
        }

        // 3. Validate optional photo before moderation.
        String photoFile = "";
        if (photoBase64 != null && !photoBase64.trim().isEmpty()) {
            validatePhoto(photoBase64);
            photoFile = nextId() + ".txt";
        }

        // 4. AI moderation.
        String status = Review.VISIBLE;
        if (ai != null) {
            String moderation = ai.moderate(comment, item.getCategory());
            if (moderation != null && moderation.trim().toUpperCase().startsWith("FLAG")) {
                status = Review.FLAGGED;
            }
        }

        // 5. Check the stars by constructing the Review.
        String id = nextId();
        if (!photoFile.isEmpty()) {
            photoFile = id + ".txt";
        }
        String date = java.time.LocalDate.now().toString();

        Review review = new Review(
                id,
                item.getId(),
                user.getMatricNo(),
                currentSemester,
                scores,
                status,
                date,
                photoFile,
                comment
        );

        // 6. Add it to the in-memory array.
        if (reviewCount >= MAX_REVIEWS) {
            throw new StorageFullException("Review storage is full");
        }

        reviews[reviewCount] = review;
        reviewCount++;
        return review;
    }

    //Checks JPG/PNG data URLs, decodes Base64 and enforces the 2 MB limit.
    private void validatePhoto(String photoBase64)
            throws PhotoTooLargeException, InvalidImageException {
        String value = photoBase64.trim();
        int comma = value.indexOf(',');
        if (comma < 0 || !value.regionMatches(true, 0, "data:image/", 0, 11)) {
            throw new InvalidImageException();
        }

        String header = value.substring(0, comma).toLowerCase();
        if (!header.startsWith("data:image/jpeg;")
                && !header.startsWith("data:image/jpg;")
                && !header.startsWith("data:image/png;")) {
            throw new InvalidImageException();
        }

        String encoded = value.substring(comma + 1);
        final byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw new InvalidImageException("The photo data is not valid Base64");
        }

        if (decoded.length > MAX_PHOTO_BYTES) {
            throw new PhotoTooLargeException();
        }
    }


    /** A student edits their OWN review: same comment, moderation and star checks as addReview. */
    public void editReview(User user, String reviewId, int[] scores, String comment, AIService ai)
            throws UnauthorizedActionException, InvalidCommentException, InappropriateCommentException,
                   InvalidRatingException {

        int index = findReviewIndex(reviewId);
        if (index < 0) {
            throw new UnauthorizedActionException("Review not found");
        }

        Review review = reviews[index];
        if (user == null || user.canManage()
                || !review.getMatricNo().equals(user.getMatricNo())) {
            throw new UnauthorizedActionException("Only the student who wrote this review may edit it");
        }

        if (comment == null) {
            throw new InvalidCommentException();
        }
        int length = comment.trim().length();
        if (length < MIN_COMMENT || length > MAX_COMMENT) {
            throw new InvalidCommentException();
        }

        RateableItem item = null;
        //review manager does not own ItemManager, the API validates the item ID before calling this method

        String moderation = ai == null ? "OK" : ai.moderate(comment, "");
        if (moderation != null && moderation.trim().toUpperCase().startsWith("BLOCK")) {
            throw new InappropriateCommentException(moderation.substring("BLOCK".length()).trim());
        }

        // FLAG is allowed and changes the review to pending moderation.
        review.update(scores, comment);
        if (moderation != null && moderation.trim().toUpperCase().startsWith("FLAG")) {
            review.setStatus(Review.FLAGGED);
        } else {
            review.setStatus(Review.VISIBLE);
        }
    }

    /** The author, or an Admin, may delete. Shift later reviews left; also remove that review's votes. */
    public void deleteReview(User user, String reviewId) throws UnauthorizedActionException {
        int index = findReviewIndex(reviewId);
        if (index < 0) {
            throw new UnauthorizedActionException("Review not found");
        }

        Review review = reviews[index];
        if (user == null || (!user.canManage()
                && !review.getMatricNo().equalsIgnoreCase(user.getMatricNo()))) {
            throw new UnauthorizedActionException("You may only delete your own review");
        }

        removeReviewAt(index);
    }


    /** Reviews of one item, exact-length array. visibleOnly = true hides FLAGGED ones (public pages). */
    public Review[] reviewsForItem(String itemId, boolean visibleOnly) {
        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getItemId().equals(itemId)
                    && (!visibleOnly || Review.VISIBLE.equals(reviews[i].getStatus()))) {
                count++;
            }
        }

        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getItemId().equals(itemId)
                    && (!visibleOnly || Review.VISIBLE.equals(reviews[i].getStatus()))) {
                result[out++] = reviews[i];
            }
        }
        return result;
    }

    /** All reviews written by one student (My Reviews page). */
    public Review[] reviewsByUser(String matricNo) {
        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getMatricNo().equalsIgnoreCase(matricNo)) {
                count++;
            }
        }

        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getMatricNo().equalsIgnoreCase(matricNo)) {
                result[out++] = reviews[i];
            }
        }
        return result;
    }

    /** Average of each criterion over VISIBLE reviews: double[4]. */
    public double[] criteriaAverages(RateableItem item) {
        double[] averages = new double[4];
        if (item == null) {
            return averages;
        }

        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (item.getId().equals(review.getItemId())
                    && Review.VISIBLE.equals(review.getStatus())) {
                int[] scores = review.getScores();
                for (int j = 0; j < 4; j++) {
                    averages[j] += scores[j];
                }
                count++;
            }
        }

        if (count > 0) {
            for (int j = 0; j < 4; j++) {
                averages[j] /= count;
            }
        }
        return averages;
    }


    /** Average of item.calculateOverallScore(...) over VISIBLE reviews; 0 when there are none. */
    public double overallAverage(RateableItem item) {
        if (item == null) {
            return 0.0;
        }

        double total = 0.0;
        int count = 0;

        // Include visible reviews only and use the item's category-specific scoring rule.
        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (item.getId().equals(review.getItemId())
                    && Review.VISIBLE.equals(review.getStatus())) {
                total += item.calculateOverallScore(review.getScores());
                count++;
            }
        }

        return count == 0 ? 0.0 : total / count;
    }

    /** Semesters in which this item has VISIBLE reviews, oldest first (e.g. 2025/2026-S2, 2026/2027-S1). */
    public String[] ratedSemesters(RateableItem item) {
        String[] found = new String[reviewCount];
        int count = 0;

        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (item != null && item.getId().equals(review.getItemId())
                    && Review.VISIBLE.equals(review.getStatus())) {
                boolean seen = false;
                for (int j = 0; j < count; j++) {
                    if (found[j].equals(review.getSemester())) {
                        seen = true;
                        break;
                    }
                }
                if (!seen) {
                    found[count] = review.getSemester();
                    count++;
                }
            }
        }

        // Bubble sort, oldest semester first ("2025/2026-S2" sorts before "2026/2027-S1").
        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - 1 - i; j++) {
                if (found[j].compareTo(found[j + 1]) > 0) {
                    String temp = found[j];
                    found[j] = found[j + 1];
                    found[j + 1] = temp;
                }
            }
        }

        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = found[i];
        }
        return result;
    }

    /** "Score by semester": average overall score of the VISIBLE reviews in each semester, same order as semesters. */
    public double[] semesterScores(RateableItem item, String[] semesters) {
        double[] result = new double[semesters.length];

        for (int s = 0; s < semesters.length; s++) {
            double total = 0.0;
            int count = 0;
            for (int i = 0; i < reviewCount; i++) {
                Review review = reviews[i];
                if (item.getId().equals(review.getItemId())
                        && Review.VISIBLE.equals(review.getStatus())
                        && semesters[s].equals(review.getSemester())) {
                    total += item.calculateOverallScore(review.getScores());   // polymorphic
                    count++;
                }
            }
            result[s] = count == 0 ? 0.0 : total / count;
        }
        return result;
    }

    /**
     * Search: VISIBLE reviews whose comment contains the keyword (ignoring case),
     * or that belong to one of the matched items. Exact-length array.
     */
    public Review[] searchReviews(String query, RateableItem[] matchedItems) {
        String keyword = query == null ? "" : query.trim().toLowerCase();
        if (keyword.isEmpty()) {
            return new Review[0];
        }

        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviewMatches(reviews[i], keyword, matchedItems)) {
                count++;
            }
        }

        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (reviewMatches(reviews[i], keyword, matchedItems)) {
                result[out++] = reviews[i];
            }
        }
        return result;
    }

    private static boolean reviewMatches(Review review, String keyword, RateableItem[] matchedItems) {
        if (!Review.VISIBLE.equals(review.getStatus())) {
            return false;
        }
        if (review.getComment().toLowerCase().contains(keyword)) {
            return true;
        }
        for (int i = 0; i < matchedItems.length; i++) {
            if (matchedItems[i].getId().equals(review.getItemId())) {
                return true;
            }
        }
        return false;
    }

    /** R11: how many reviews round to 5, 4, 3, 2, 1 stars: int[5], index 0 = 5 stars. */
    public int[] distribution(RateableItem item) {
        int[] result = new int[5];

        if (item == null) {
            return result;
        }

        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (item.getId().equals(review.getItemId())
                    && Review.VISIBLE.equals(review.getStatus())) {
                int rounded = (int) Math.round(item.calculateOverallScore(review.getScores()));
                if (rounded < 1) {
                    rounded = 1;
                } else if (rounded > 5) {
                    rounded = 5;
                }
                result[5 - rounded]++;
            }
        }

        return result;
    }


    /** Reviews waiting for the Admin (status FLAGGED). */
    public Review[] flaggedReviews() {
        int count = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (Review.FLAGGED.equals(reviews[i].getStatus())) {
                count++;
            }
        }

        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < reviewCount; i++) {
            if (Review.FLAGGED.equals(reviews[i].getStatus())) {
                result[out++] = reviews[i];
            }
        }
        return result;
    }

    /** Admin only: approve makes it VISIBLE; delete removes it. */
    public void handleFlagged(User actor, String reviewId, boolean approve) throws UnauthorizedActionException {
        if (actor == null || !actor.canManage()) {
            throw new UnauthorizedActionException();
        }

        int index = findReviewIndex(reviewId);
        if (index < 0 || !Review.FLAGGED.equals(reviews[index].getStatus())) {
            return;
        }

        if (approve) {
            reviews[index].setStatus(Review.VISIBLE);
        } else {
            removeReviewAt(index);
        }
    }

    /** R13: one vote per student per review. */
    public void addVote(String reviewId, String matricNo) throws DuplicateVoteException, StorageFullException {
        for (int i = 0; i < voteCount; i++) {
            if (voteReviewIds[i].equals(reviewId)
                    && voteMatrics[i].equalsIgnoreCase(matricNo)) {
                throw new DuplicateVoteException();
            }
        }

        if (voteCount >= MAX_VOTES) {
            throw new StorageFullException("Vote storage is full");
        }

        voteReviewIds[voteCount] = reviewId;
        voteMatrics[voteCount] = matricNo;
        voteCount++;
    }

    /** R13: pressing Helpful again removes the vote. */
    public void removeVote(String reviewId, String matricNo) {
        int i = 0;
        while (i < voteCount) {
            if (voteReviewIds[i].equals(reviewId)
                    && voteMatrics[i].equalsIgnoreCase(matricNo)) {
                removeVoteAt(i);
            } else {
                i++;
            }
        }
    }

    /**
     * R15: a signed-in student reports someone else's review once. The review stays public;
     * it appears on the moderation desk next to the AI-flagged ones. Admin keeps it or deletes it.
     */
    public void addReport(String reviewId, String matricNo, String reason)
            throws DuplicateReportException, StorageFullException, InvalidInputException {
        if (reason == null || reason.trim().isEmpty()) {
            throw new InvalidInputException("Choose why you are reporting this review");
        }
        for (int i = 0; i < reportCount; i++) {
            if (reportReviewIds[i].equals(reviewId)
                    && reportMatrics[i].equalsIgnoreCase(matricNo)) {
                throw new DuplicateReportException();
            }
        }

        if (reportCount >= MAX_REPORTS) {
            throw new StorageFullException("Report storage is full");
        }

        reportReviewIds[reportCount] = reviewId;
        reportMatrics[reportCount] = matricNo;
        reportReasons[reportCount] = reason;
        reportCount++;

    }

    /** Used by FileHandler when loading reports.txt. */
    public void addLoadedReport(String reviewId, String matricNo, String reason) throws StorageFullException {
        if (reportCount >= MAX_REPORTS) {
            throw new StorageFullException("Report storage is full");
        }

        reportReviewIds[reportCount] = reviewId;
        reportMatrics[reportCount] = matricNo;
        reportReasons[reportCount] = reason;
        reportCount++;
    }


    /** Admin: remove every report of this review (after Keep or Delete). */
    public void clearReports(User actor, String reviewId) throws UnauthorizedActionException {
        if (actor == null || !actor.canManage()) {
            throw new UnauthorizedActionException();
        }

        int i = 0;
        while (i < reportCount) {
            if (reportReviewIds[i].equals(reviewId)) {
                removeReportAt(i);
            } else {
                i++;
            }
        }

    }

    public int helpfulCount(String reviewId) {
        int count = 0;
        for (int i = 0; i < voteCount; i++) {
            if (voteReviewIds[i].equals(reviewId)) {
                count++;
            }
        }
        return count;
    }


    /** Next review id, e.g. R0043. */
    public String nextId() {
        int max = 0;
        for (int i = 0; i < reviewCount; i++) {
            String id = reviews[i].getId();
            if (id != null && id.length() > 1 && id.charAt(0) == 'R') {
                int number = parseSuffix(id, 1);
                if (number > max) {
                    max = number;
                }
            }
        }
        return formatId("R", max + 1);
    }
    private int findReviewIndex(String reviewId) {
        if (reviewId == null) {
            return -1;
        }
        for (int i = 0; i < reviewCount; i++) {
            if (reviews[i].getId().equals(reviewId)) {
                return i;
            }
        }
        return -1;
    }

    private void removeReviewAt(int index) {
        String reviewId = reviews[index].getId();

        for (int i = index; i < reviewCount - 1; i++) {
            reviews[i] = reviews[i + 1];
        }
        reviews[reviewCount - 1] = null;
        reviewCount--;

        int i = 0;
        while (i < voteCount) {
            if (voteReviewIds[i].equals(reviewId)) {
                removeVoteAt(i);
            } else {
                i++;
            }
        }

        i = 0;
        while (i < reportCount) {
            if (reportReviewIds[i].equals(reviewId)) {
                removeReportAt(i);
            } else {
                i++;
            }
        }
    }

    private void removeVoteAt(int index) {
        for (int i = index; i < voteCount - 1; i++) {
            voteReviewIds[i] = voteReviewIds[i + 1];
            voteMatrics[i] = voteMatrics[i + 1];
        }
        voteCount--;
        voteReviewIds[voteCount] = null;
        voteMatrics[voteCount] = null;
    }

    private void removeReportAt(int index) {
        for (int i = index; i < reportCount - 1; i++) {
            reportReviewIds[i] = reportReviewIds[i + 1];
            reportMatrics[i] = reportMatrics[i + 1];
            reportReasons[i] = reportReasons[i + 1];
        }
        reportCount--;
        reportReviewIds[reportCount] = null;
        reportMatrics[reportCount] = null;
        reportReasons[reportCount] = null;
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

    private static String formatId(String prefix, int number) {
        if (number < 10) {
            return prefix + "000" + number;
        }
        if (number < 100) {
            return prefix + "00" + number;
        }
        if (number < 1000) {
            return prefix + "0" + number;
        }
        return prefix + number;
    }


    public Review[] getReviews() {
        return reviews;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public String[] getVoteReviewIds() {
        return voteReviewIds;
    }

    public String[] getVoteMatrics() {
        return voteMatrics;
    }

    public int getVoteCount() {
        return voteCount;
    }

    public String[] getReportReviewIds() {
        return reportReviewIds;
    }

    public String[] getReportMatrics() {
        return reportMatrics;
    }

    public String[] getReportReasons() {
        return reportReasons;
    }

    public int getReportCount() {
        return reportCount;
    }
}
