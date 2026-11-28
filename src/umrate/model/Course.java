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

    /** departmentField is the raw items.txt field: "ALL", one department, or several joined by ";". */
    public Course(String id, String code, String name, String faculty, String departmentField, int credits) {
        super(id, name);
        this.code = code;
        this.faculty = faculty;
        this.credits = credits;
        setDepartments(departmentField);
    }

    /** Split departmentField on ";" into the departments array (trim each, skip empty parts, at most MAX_DEPARTMENTS). */
    private void setDepartments(String departmentField) {
        // TODO Member A
        throw new UnsupportedOperationException("TODO setDepartments");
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

    /** Used by the department filter: true when this course is ALL, or the department is in the array. */
    public boolean isForDepartment(String department) {
        // TODO Member A
        throw new UnsupportedOperationException("TODO isForDepartment");
    }

    /** Exact-length copy for the API, e.g. {"ALL"} or {"Software Engineering", "Artificial Intelligence"}. */
    public String[] getDepartments() {
        // TODO Member A
        throw new UnsupportedOperationException("TODO getDepartments");
    }

    public int getCredits() {
        return credits;
    }

    /** Year 1-4, read from the first digit in the code (WIX1002 = Year 1). Check this rule with real codes. */
    public int getYear() {
        // TODO Member A: find the first digit in code and return it as an int (0 if there is none)
        throw new UnsupportedOperationException("TODO getYear");
    }

    @Override
    public String getCategory() {
        return "COURSE";
    }

    /** Difficulty and Workload are word scales (Very easy .. Very hard), not "better or worse". */
    @Override
    public String[] getCriteria() {
        return new String[] { "Difficulty", "Workload", "Usefulness", "Teaching materials" };
    }

    /** Only Usefulness (index 2) and Teaching materials (index 3) count toward the score. */
    @Override
    public double calculateOverallScore(int[] scores) {
        // TODO Member A: return the average of scores[2] and scores[3]
        throw new UnsupportedOperationException("TODO Course.calculateOverallScore");
    }

    @Override
    public String toFileLine() {
        // TODO Member A: COURSE|id|code|name|faculty|departments|credits  (departments joined with ";", or ALL)
        throw new UnsupportedOperationException("TODO Course.toFileLine");
    }
}
