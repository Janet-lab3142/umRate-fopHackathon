package umrate.model;

import umrate.exception.DuplicateRatingException;

/**
 * Parent of the 4 categories: Course, Cafe, StudySpot, StudentParty (spec section 6).
 * The methods below are where the polymorphism happens, so keep their names exactly as they are:
 * the report and the video point at them.
 * Owner: Member A.
 */
public abstract class RateableItem {

    protected String id;     // C001, F003, S001, P001
    protected String name;

    public RateableItem(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /** Word used as the first field in items.txt: COURSE, CAFE, STUDYSPOT or PARTY. */
    public abstract String getCategory();

    /** The 4 criteria, in the same order as Review.scores (spec section 3). */
    public abstract String[] getCriteria();

    /**
     * Overall score of ONE review.
     * Default: the average of all 4 scores.
     * Course overrides this (only Usefulness and Teaching materials count).
     */
    public double calculateOverallScore(int[] scores) {
        // TODO Member A: return the average of scores[0..3]
        throw new UnsupportedOperationException("TODO calculateOverallScore");
    }

    /**
     * R4: one review per student per item.
     * StudentParty overrides this for R5 (one review per party per SEMESTER).
     * Only look at the first reviewCount entries of the array.
     */
    public void checkCanRate(String matricNo, Review[] reviews, int reviewCount, String currentSemester)
            throws DuplicateRatingException {
        // TODO Member A: loop over reviews; if one has this item's id AND this matricNo, throw DuplicateRatingException
        throw new UnsupportedOperationException("TODO checkCanRate");
    }

    /** Name shown next to a review. StudentParty overrides this to return "Anonymous" (R6). */
    public String getReviewerDisplayName(String studentName) {
        // TODO Member A: return the student's real name
        throw new UnsupportedOperationException("TODO getReviewerDisplayName");
    }

    /**
     * One line of items.txt, fields separated by |.
     * Each subclass writes its own extra fields, e.g.
     * COURSE|C001|WIX1002|Fundamentals of Programming|FSKTM|ALL|5
     * CAFE|F003|KK12 Cafe|Nasi lemak, drinks|Kolej Kediaman 12
     */
    public abstract String toFileLine();
}
