package umrate.model;

/**
 * A course, e.g. WIX1002 Fundamentals of Programming.
 * Has 4 extra fields the other categories do not have (code, faculty, departments, credits).
 * A course can belong to several departments of its faculty. In items.txt the department field is
 *   ALL                                         a core course for every department (WIX1002)
 *   Software Engineering;Artificial Intelligence  several departments, separated by ;
 *   Software Engineering                        just one
 * Owner: Member A.
 */
public class Course extends RateableItem {

    private String code;        // WIX1002
    private String faculty;     // FSKTM
    public static final String ALL_DEPARTMENTS = "ALL";
    public static final int MAX_DEPARTMENTS = 10;
    private String[] departments = new String[MAX_DEPARTMENTS];   // plain array + counter, no java.util
    private int departmentCount = 0;                              // {"ALL"} for a faculty-wide core course
    private int credits;

    /**
     * departmentField is the raw items.txt field: "ALL", one department, or several joined by ";".
     */
    public Course(String id, String code, String name, String faculty, String departmentField, int credits) {
        super(id, name);
        this.code = code;
        this.faculty = faculty;
        this.credits = credits;
        setDepartments(departmentField);
    }

    /**
     * Split departmentField on ";" into the departments array (trim each, skip empty parts, at most MAX_DEPARTMENTS).
     */
    private void setDepartments(String departmentField) {
        // Clear previous values before parsing the department field.
        departmentCount = 0;
        if (departmentField == null || departmentField.trim().isEmpty()) {
            return;
        }

        // Split departments on semicolons without using a collection.
        int start = 0;
        while (start <= departmentField.length() && departmentCount < MAX_DEPARTMENTS) {
            int separator = departmentField.indexOf(';', start);
            int end = separator < 0 ? departmentField.length() : separator;
            String department = departmentField.substring(start, end).trim();

            if (!department.isEmpty()) {
                departments[departmentCount] = department;
                departmentCount++;
            }

            if (separator < 0) {
                break;
            }
            start = separator + 1;
        }
    }

    public String getCode() {
        return code;
    }

    public String getFaculty() {
        return faculty;
    }

    public boolean isForAllDepartments() {
        return departmentCount == 1 && ALL_DEPARTMENTS.equals(departments[0]);
    }

    /**
     * Used by the department filter: true when this course is ALL, or the department is in the array.
     */
    public boolean isForDepartment(String department) {
        // A course marked ALL is available to every department.
        if (isForAllDepartments()) {
            return true;
        }
        if (department == null) {
            return false;
        }

        // Otherwise, check whether the department appears in this course's list.
        for (int i = 0; i < departmentCount; i++) {
            if (departments[i].equalsIgnoreCase(department.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Exact-length copy for the API, e.g. {"ALL"} or {"Software Engineering", "Artificial Intelligence"}.
     */
    public String[] getDepartments() {
        // Return only the populated entries, not the full-capacity array.
        String[] result = new String[departmentCount];
        for (int i = 0; i < departmentCount; i++) {
            result[i] = departments[i];
        }
        return result;
    }

    public int getCredits() {
        return credits;
    }

    /**
     * Year 1-4, read from the first digit in the code (WIX1002 = Year 1). Check this rule with real codes.
     */
    public int getYear() {
        // The first digit in the course code represents its year.
        if (code == null) {
            return 0;
        }

        for (int i = 0; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch >= '0' && ch <= '9') {
                return ch - '0';
            }
        }
        return 0;
    }

    @Override
    public String getCategory() {
        return "COURSE";
    }

    /**
     * Difficulty and Workload are word scales (Very easy .. Very hard), not "better or worse".
     */
    @Override
    public String[] getCriteria() {
        return new String[]{"Difficulty", "Workload", "Usefulness", "Teaching materials"};
    }

    /**
     * Only Usefulness (index 2) and Teaching materials (index 3) count toward the score.
     */
    @Override
    public double calculateOverallScore(int[] scores) {
        // Course overall scores use only Usefulness and Teaching materials.
        if (scores == null || scores.length < 4) {
            return 0.0;
        }
        return (scores[2] + scores[3]) / 2.0;
    }

    @Override
    public String[] getFilters() {
        return new String[] { "top", "light", "easy" };
    }

    /** 4 stars and up (score = usefulness + materials only), lighter workload, easier content. */
    @Override
    public boolean matchesFilter(String filter, double[] criteriaAvg, double overall,
                                 int reviewCount, double trendChange) {
        if (reviewCount == 0) {
            return false;
        }
        if ("top".equals(filter)) {
            return overall >= 4.0;
        }
        if ("light".equals(filter)) {
            return criteriaAvg[1] <= 3.5;   // Workload
        }
        if ("easy".equals(filter)) {
            return criteriaAvg[0] <= 3.0;   // Difficulty
        }
        return super.matchesFilter(filter, criteriaAvg, overall, reviewCount, trendChange);
    }

    @Override
    public String toFileLine() {
        // Join the department names using the TXT format separator.
        String departmentField = "";
        for (int i = 0; i < departmentCount; i++) {
            if (i > 0) {
                departmentField += ";";
            }
            departmentField += departments[i];
        }

        // Replace characters that would break the one-record-per-line format.
        String safeCode = safeField(code);
        String safeName = safeField(name);
        String safeFaculty = safeField(faculty);
        String safeDepartments = safeField(departmentField);

        return "COURSE|" + id + "|" + safeCode + "|" + safeName + "|"
                + safeFaculty + "|" + safeDepartments + "|" + credits;
    }

    private static String safeField(String value) {
        // Replace file separators and line breaks so one item stays on one line.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }
}
