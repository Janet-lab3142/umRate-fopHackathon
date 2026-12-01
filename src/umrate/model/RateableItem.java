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

        if (scores == null || scores.length < 4){
            return 0.0; //return 0 when the score array does not contain four criteria
        }
        // The default score is the average of all four criteria.
        return (scores[0] + scores[1] + scores[2] + scores[3]) / 4.0;
    }

    /**
     * R4: one review per student per item.
     * StudentParty overrides this for R5 (one review per party per SEMESTER).
     * Only look at the first reviewCount entries of the array.
     */
    public void checkCanRate(String matricNo, Review[] reviews, int reviewCount, String currentSemester)
            throws DuplicateRatingException {
        // Check each loaded review for the same item and student.
        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (review != null
                    && id.equals(review.getItemId())
                    && matricNo.equalsIgnoreCase(review.getMatricNo())) {
                throw new DuplicateRatingException();
            }
        }
    }

    /** Name shown next to a review. StudentParty overrides this to return "Anonymous" (R6). */
    public String getReviewerDisplayName(String studentName) {
        return studentName; //regular items show the reviewer's real name.
    }

    /**
     * One line of items.txt, fields separated by |.
     * Each subclass writes its own extra fields, e.g.
     * COURSE|C001|WIX1002|Fundamentals of Programming|FSKTM|ALL|5
     * CAFE|F003|KK12 Cafe|Nasi lemak, drinks|Kolej Kediaman 12
     */
    public abstract String toFileLine();
}
