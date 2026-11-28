package umrate.model;

import umrate.exception.DuplicateRatingException;

/**
 * A student political party. Use fictional names (Party A / B / C) in the demo.
 * Two rules differ from the other categories, and both are overrides:
 *   R5 one review per party per SEMESTER  -> checkCanRate()
 *   R6 reviewer always shown as Anonymous -> getReviewerDisplayName()
 * Owner: Member A.
 */
public class StudentParty extends RateableItem {

    private String description;

    public StudentParty(String id, String name, String description) {
        super(id, name);
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String getCategory() {
        return "PARTY";
    }

    @Override
    public String[] getCriteria() {
        return new String[] { "Promises kept", "Transparency", "Activities", "Responsiveness" };
    }

    /** R5: same as the parent, but only reviews from currentSemester count. */
    @Override
    public void checkCanRate(String matricNo, Review[] reviews, int reviewCount, String currentSemester)
            throws DuplicateRatingException {
        // TODO Member A: throw DuplicateRatingException only if this student reviewed this party in currentSemester
        throw new UnsupportedOperationException("TODO StudentParty.checkCanRate");
    }

    /** R6: never show who wrote a party review. The matric no. is still stored, to stop duplicates. */
    @Override
    public String getReviewerDisplayName(String studentName) {
        // TODO Member A
        throw new UnsupportedOperationException("TODO StudentParty.getReviewerDisplayName");
    }

    @Override
    public String toFileLine() {
        // TODO Member A: PARTY|id|name|description
        throw new UnsupportedOperationException("TODO StudentParty.toFileLine");
    }
}
