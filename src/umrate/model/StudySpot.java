package umrate.model;

/**
 * A study spot, e.g. Main Library, Level 2.
 * Owner: Member A.
 */
public class StudySpot extends RateableItem {

    private String description;  // Quiet floor, sockets along the walls
    private String location;     // Main Library

    public StudySpot(String id, String name, String description, String location) {
        super(id, name);
        this.description = description;
        this.location = location;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    @Override
    public String getCategory() {
        return "STUDYSPOT";
    }

    @Override
    public String[] getCriteria() {
        return new String[] { "Quietness", "Seats", "Sockets", "WiFi" };
    }

    @Override
    public String[] getFilters() {
        return new String[] { "quiet", "sockets", "seats", "late" };
    }

    /** Very quiet, plenty of sockets and easy to get a seat come from the reviews; open late is a tag. */
    @Override
    public boolean matchesFilter(String filter, double[] criteriaAvg, double overall,
                                 int reviewCount, double trendChange) {
        if ("quiet".equals(filter)) {
            return reviewCount > 0 && criteriaAvg[0] >= 4.3;
        }
        if ("sockets".equals(filter)) {
            return reviewCount > 0 && criteriaAvg[2] >= 4.0;
        }
        if ("seats".equals(filter)) {
            return reviewCount > 0 && criteriaAvg[1] >= 3.8;
        }
        return super.matchesFilter(filter, criteriaAvg, overall, reviewCount, trendChange);
    }

    @Override
    public String toFileLine() {
        // Save the study spot fields in the order expected by FileHandler.
        return "STUDYSPOT|" + id + "|" + safeField(name) + "|"
                + safeField(description) + "|" + safeField(location);
    }

    private static String safeField(String value) {
        // Replace file separators and line breaks so one item stays on one line.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }
}
