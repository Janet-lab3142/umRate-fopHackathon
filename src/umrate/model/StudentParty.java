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

    public String getCategory() {
        return "PARTY";
    }

    public String[] getCriteria() {
        return new String[]{"Promises kept", "Transparency", "Activities", "Responsiveness"};
    }

    /**
     * R5: same as the parent, but only reviews from currentSemester count.
     */
    public void checkCanRate(String matricNo, Review[] reviews, int reviewCount, String currentSemester)
            throws DuplicateRatingException {
        // A student may review this party again in a different semester.
        for (int i = 0; i < reviewCount; i++) {
            Review review = reviews[i];
            if (review != null
                    && id.equals(review.getItemId())
                    && matricNo.equalsIgnoreCase(review.getMatricNo())
                    && currentSemester.equals(review.getSemester())) {
                throw new DuplicateRatingException();
            }
        }
    }

    /**
     * R6: never show who wrote a party review. The matric no. is still stored, to stop duplicates.
     */
    public String getReviewerDisplayName(String studentName) {
        // Party reviews never reveal the reviewer's real name.
        return "Anonymous";
    }

    public String toFileLine() {
        // Replace characters that would break the TXT record format.
        String safeName = safeField(name);
        String safeDescription = safeField(description);
        return "PARTY|" + id + "|" + safeName + "|" + safeDescription;
    }

    private static String safeField(String value) {
        // Replace file separators and line breaks so one item stays on one line.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }
}
