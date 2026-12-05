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
    public String[] getFilters() {
        return new String[] { "top", "cheap", "aircon", "late" };
    }

    /** Highly rated from the reviews; under RM10, air-con and open late are tags in details.txt. */
    @Override
    public boolean matchesFilter(String filter, double[] criteriaAvg, double overall,
                                 int reviewCount, double trendChange) {
        if ("top".equals(filter)) {
            return reviewCount > 0 && overall >= 3.8;
        }
        return super.matchesFilter(filter, criteriaAvg, overall, reviewCount, trendChange);
    }

    @Override
    public String toFileLine() {
        // Save the cafe fields in the order expected by FileHandler.
        return "CAFE|" + id + "|" + safeField(name) + "|"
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
