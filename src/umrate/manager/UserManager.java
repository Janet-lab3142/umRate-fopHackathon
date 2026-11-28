package umrate.manager;

import umrate.exception.DuplicateUserException;
import umrate.exception.InvalidLoginException;
import umrate.exception.InvalidMatricException;
import umrate.exception.StorageFullException;
import umrate.model.User;

/**
 * Keeps every user in a plain array + counter (no ArrayList).
 * Owner: Member B.
 */
public class UserManager {

    public static final int MAX_USERS = 500;

    private User[] users = new User[MAX_USERS];
    private int userCount = 0;

    /** Used by FileHandler when loading users.txt. Throws StorageFullException when the array is full. */
    public void addLoaded(User user) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoaded");
    }

    /**
     * R2: matric no. = 1 letter + 7 digits, and not registered before.
     * New users are always Students; Admins are added by hand in users.txt.
     */
    public User register(String matricNo, String name, String password)
            throws InvalidMatricException, DuplicateUserException, StorageFullException {
        // TODO Member B: validate format, check duplicates, hash the password, create a Student, add it
        throw new UnsupportedOperationException("TODO register");
    }

    /** Returns the user, or throws InvalidLoginException for an unknown matric no. or wrong password. */
    public User login(String matricNo, String password) throws InvalidLoginException {
        // TODO Member B: compare hashPassword(password) with the stored hash
        throw new UnsupportedOperationException("TODO login");
    }

    /** Returns null when not found (callers decide which exception to throw). */
    public User findByMatric(String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO findByMatric");
    }

    /** true for 1 letter + 7 digits, e.g. U2102345. Check each char yourself or use String.matches(). */
    public static boolean isValidMatric(String matricNo) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO isValidMatric");
    }

    /** SHA-256 of the password as a hex string, using java.security.MessageDigest (not a Collection). */
    public static String hashPassword(String password) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO hashPassword");
    }

    public User[] getUsers() {
        return users;
    }

    public int getUserCount() {
        return userCount;
    }
}
