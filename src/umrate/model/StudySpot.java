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

    public String getCategory() {
        return "STUDYSPOT";
    }

    public String[] getCriteria() {
        return new String[] { "Quietness", "Seats", "Sockets", "WiFi" };
    }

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
