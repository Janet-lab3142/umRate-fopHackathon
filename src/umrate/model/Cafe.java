package umrate.model;

/**
 * A cafe or food place, e.g. KK12 Cafe.
 * Owner: Member A.
 */
public class Cafe extends RateableItem {

    private String description;  // Nasi lemak, drinks
    private String location;     // Kolej Kediaman 12

    public Cafe(String id, String name, String description, String location) {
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
        return "CAFE";
    }

    @Override
    public String[] getCriteria() {
        return new String[] { "Taste", "Price", "Hygiene", "Environment" };
    }

    @Override
    public String toFileLine() {
        // TODO Member A: CAFE|id|name|description|location
        throw new UnsupportedOperationException("TODO Cafe.toFileLine");
    }
}
