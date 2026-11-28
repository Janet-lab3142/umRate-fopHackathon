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
    public String toFileLine() {
        // TODO Member A: STUDYSPOT|id|name|description|location
        throw new UnsupportedOperationException("TODO StudySpot.toFileLine");
    }
}
