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

    /** Used by FileHandler when loading reviews.txt. */
    public void addLoaded(Review review) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoaded");
    }

    /** Used by FileHandler when loading votes.txt. */
    public void addLoadedVote(String reviewId, String matricNo) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoadedVote");
    }

    /**
     * The main "rate" action. Order of checks:
     *   1. item.checkCanRate(...)            R4 / R5   (polymorphic: parties check per semester)
     *   2. comment length 10-500             R7
     *   3. photo size and type (R14 only)    PhotoTooLargeException / InvalidImageException
     *   4. ai.moderate(...)                  R8  BLOCK throws, FLAG -> status FLAGGED
     *   5. new Review(...)                   R3  constructor checks the stars
     *   6. add to the array                  R12
     * photoBase64 is null when there is no photo. Parties never take a photo.
     */
    public Review addReview(User user, RateableItem item, int[] scores, String comment, String photoBase64,
                            String currentSemester, AIService ai)
            throws DuplicateRatingException, InvalidCommentException, InappropriateCommentException,
                   InvalidRatingException, StorageFullException, PhotoTooLargeException, InvalidImageException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addReview");
    }

    /** A student edits their OWN review: same comment, moderation and star checks as addReview. */
    public void editReview(User user, String reviewId, int[] scores, String comment, AIService ai)
            throws UnauthorizedActionException, InvalidCommentException, InappropriateCommentException,
                   InvalidRatingException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO editReview");
    }

    /** The author, or an Admin, may delete. Shift later reviews left; also remove that review's votes. */
    public void deleteReview(User user, String reviewId) throws UnauthorizedActionException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO deleteReview");
    }

    /** Reviews of one item, exact-length array. visibleOnly = true hides FLAGGED ones (public pages). */
    public Review[] reviewsForItem(String itemId, boolean visibleOnly) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO reviewsForItem");
    }

    /** All reviews written by one student (My Reviews page). */
    public Review[] reviewsByUser(String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO reviewsByUser");
    }

    /** Average of each criterion over VISIBLE reviews: double[4]. */
    public double[] criteriaAverages(RateableItem item) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO criteriaAverages");
    }

    /** Average of item.calculateOverallScore(...) over VISIBLE reviews; 0 when there are none. */
    public double overallAverage(RateableItem item) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO overallAverage");
    }

    /** R11: how many reviews round to 5, 4, 3, 2, 1 stars: int[5], index 0 = 5 stars. */
    public int[] distribution(RateableItem item) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO distribution");
    }

    /** Reviews waiting for the Admin (status FLAGGED). */
    public Review[] flaggedReviews() {
        // TODO Member B
        throw new UnsupportedOperationException("TODO flaggedReviews");
    }

    /** Admin only: approve makes it VISIBLE; delete removes it. */
    public void handleFlagged(User actor, String reviewId, boolean approve) throws UnauthorizedActionException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO handleFlagged");
    }

    /** R13: one vote per student per review. */
    public void addVote(String reviewId, String matricNo) throws DuplicateVoteException, StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addVote");
    }

    /** R13: pressing Helpful again removes the vote. */
    public void removeVote(String reviewId, String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO removeVote");
    }

    /**
     * R15: a signed-in student reports someone else's review once. The review stays public;
     * it appears on the moderation desk next to the AI-flagged ones. Admin keeps it or deletes it.
     */
    public void addReport(String reviewId, String matricNo, String reason)
            throws DuplicateReportException, StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addReport");
    }

    /** Used by FileHandler when loading reports.txt. */
    public void addLoadedReport(String reviewId, String matricNo, String reason) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoadedReport");
    }

    /** Admin: remove every report of this review (after Keep or Delete). */
    public void clearReports(User actor, String reviewId) throws UnauthorizedActionException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO clearReports");
    }

    public int helpfulCount(String reviewId) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO helpfulCount");
    }

    /** Next review id, e.g. R0043. */
    public String nextId() {
        // TODO Member B
        throw new UnsupportedOperationException("TODO nextId");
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
