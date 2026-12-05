package umrate.model;

/**
 * Parent of Student and Admin (the second inheritance tree, spec section 6).
 * Owner: Member A.
 */
public abstract class User {

    protected String matricNo;      // 22102345
    protected String name;
    protected String passwordHash;  // SHA-256, never the real password
    protected String email = "";    // Siswamail, <matric no.>@siswa.um.edu.my (empty for older accounts)

    public User(String matricNo, String name, String passwordHash) {
        this.matricNo = matricNo;
        this.name = name;
        this.passwordHash = passwordHash;
    }

    public String getMatricNo() {
        return matricNo;
    }

    public String getName() {
        return name;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim().toLowerCase();
    }

    /** STUDENT or ADMIN; also the first field in users.txt. */
    public abstract String getRole();

    /** Admin returns true. Managers call this before add / delete item and moderation actions (R10). */
    public abstract boolean canManage();

    /** ROLE|matricNo|name|passwordHash, plus |email when the account has one */
    public String toFileLine() {
        String safeName = name == null ? "" : name; // use empty string if the name is null

        //replace special characters so they do not break the format
        safeName = safeName.replace('|', '/') //separate words
                .replace('\n', ' ') //line break change to space
                .replace('\r', ' ');

        String line = getRole() + "|" + matricNo + "|" + safeName + "|" + passwordHash; //user.txt format: ROLE|matricNo|name|passwordHash
        return email.isEmpty() ? line : line + "|" + email;
    }
}
