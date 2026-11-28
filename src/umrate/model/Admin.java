package umrate.model;

/**
 * A moderator. Can add / delete items, handle AI-flagged reviews and set the semester.
 * Cannot change anyone's stars (spec section 2).
 * Owner: Member A.
 */
public class Admin extends User {

    public Admin(String matricNo, String name, String passwordHash) {
        super(matricNo, name, passwordHash);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    @Override
    public boolean canManage() {
        // TODO Member A
        throw new UnsupportedOperationException("TODO Admin.canManage");
    }
}
