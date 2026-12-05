package umrate.manager;

import umrate.exception.InvalidInputException;
import umrate.exception.InvalidPasswordException;

import umrate.exception.DuplicateUserException;
import umrate.exception.InvalidLoginException;
import umrate.exception.InvalidMatricException;
import umrate.exception.StorageFullException;
import umrate.model.User;
import umrate.model.Student;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;


/**
 * Keeps every user in a plain array + counter (no ArrayList).
 * Owner: Tiang.
 */
public class UserManager {

    public static final int MAX_USERS = 500;

    private User[] users = new User[MAX_USERS];
    private int userCount = 0;

    /** Used by FileHandler when loading users.txt. Throws StorageFullException when the array is full. */
    public void addLoaded(User user)
            throws StorageFullException {
        if (user == null) {
            return;
        }
        if (userCount >= MAX_USERS) {
            throw new StorageFullException("User storage is full");
        }

        users[userCount] = user;
        userCount++;
    }

    /**
     * R2: matric no. = 8 digits, and not registered before.
     * New users are always Students; Admins are added by hand in users.txt.
     */
    public User register(String matricNo, String name, String password)
            throws InvalidMatricException, DuplicateUserException, StorageFullException,
                   InvalidInputException, InvalidPasswordException {
        if (!isValidMatric(matricNo)) {
            throw new InvalidMatricException();
        }
        checkNewAccount(name, password);

        if (findByMatric(matricNo) != null) {
            throw new DuplicateUserException();
        }

        if (userCount >= MAX_USERS) {
            throw new StorageFullException("User storage is full");
        }

        if (name == null || password == null) {
            throw new IllegalArgumentException("Name and password are required");
        }

        User student = new Student(matricNo, name.trim(), hashPassword(password));

        users[userCount] = student;
        userCount++;
        return student;
    }

    public static final int MIN_PASSWORD = 8;

    /** Sign-up rules for the name and password, checked before the email code is sent and again on register. */
    public static void checkNewAccount(String name, String password)
            throws InvalidInputException, InvalidPasswordException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Enter your name");
        }
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new InvalidPasswordException();
        }
    }

    /** Returns the user, or throws InvalidLoginException for an unknown matric no. or wrong password. */
    public User login(String matricNo, String password) throws InvalidLoginException {
        if (matricNo == null || password == null) {
            throw new InvalidLoginException();
        }

        User user = findByMatric(matricNo);
        if (user == null) {
            throw new InvalidLoginException();
        }

        String suppliedHash = hashPassword(password);
        if (!suppliedHash.equals(user.getPasswordHash())) {
            throw new InvalidLoginException();
        }

        return user;
    }

    /** Returns null when not found (callers decide which exception to throw). */
    public User findByMatric(String matricNo) {
        if (matricNo == null) {
            return null;
        }

        for (int i = 0; i < userCount; i++) {
            if (users[i].getMatricNo().equals(matricNo)) {
                return users[i];
            }
        }
        return null;
    }

    /** true for 8 digits, e.g. 22102345. Check each char yourself or use String.matches(). */
    public static boolean isValidMatric(String matricNo) {
        if (matricNo == null || matricNo.length() != 8) {
            return false;
        }

        for (int i = 0; i < matricNo.length(); i++) {
            char ch = matricNo.charAt(i);
            if (ch < '0' || ch > '9') {
                return false;
            }
        }
        return true;
    }

    /** SHA-256 of the password as a hex string, using java.security.MessageDigest (not a Collection). */
    public static String hashPassword(String password) {
        if (password == null) {
            password = "";
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            char[] hex = new char[bytes.length * 2];
            final char[] digits = "0123456789abcdef".toCharArray();

            for (int i = 0; i < bytes.length; i++) {
                int value = bytes[i] & 0xff;
                hex[i * 2] = digits[value >>> 4];
                hex[i * 2 + 1] = digits[value & 0x0f];
            }
            return new String(hex);
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is required by every Java implementation.
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    public User[] getUsers() {
        return users;
    }

    public int getUserCount() {
        return userCount;
    }
}
