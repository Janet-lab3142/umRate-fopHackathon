package umrate.model;

/** A normal UM student. Owner: Member A. */
public class Student extends User {

    public Student(String matricNo, String name, String passwordHash) {
        super(matricNo, name, passwordHash);
    }

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public boolean canManage() {
        return false; //student cannot perform moderator actions.
    }
}
