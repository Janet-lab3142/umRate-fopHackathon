package umrate.model;

/**
 * One logged-in browser. Created at login; the token goes in the Authorization header of every request.
 * ApiServer keeps Session[] sessions + sessionCount (no ArrayList).
 * Not saved to a file: logging in again after a restart is fine.
 * Owner: Member C.
 */
public class Session {

    private String token;
    private User user;

    public Session(String token, User user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public User getUser() {
        return user;
    }
}
