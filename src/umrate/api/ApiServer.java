package umrate.api;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import umrate.ai.AIService;
import umrate.exception.NotLoggedInException;
import umrate.exception.UMRateException;
import umrate.manager.ItemManager;
import umrate.manager.ReviewManager;
import umrate.manager.SuggestionManager;
import umrate.manager.UserManager;
import umrate.model.Session;
import umrate.model.User;
import umrate.storage.FileHandler;

/**
 * The only bridge between the web frontend (web/) and Java (spec section 9).
 * JDK built-in HttpServer on http://localhost:8080. It also serves the files in web/.
 * Every request goes through handleApi(), which catches UMRateException in ONE place and
 * sends {"error": message} with e.getHttpStatus(). That is how every exception reaches the screen.
 * Owner: Member C.
 */
public class ApiServer {

    public static final int PORT = 8080;
    public static final int MAX_SESSIONS = 200;
    public static final String WEB_DIR = "web/";

    private UserManager users;
    private ItemManager items;
    private ReviewManager reviews;
    private SuggestionManager suggestions;
    private AIService ai;
    private FileHandler files;
    private String currentSemester;

    private Session[] sessions = new Session[MAX_SESSIONS];
    private int sessionCount = 0;

    public ApiServer(UserManager users, ItemManager items, ReviewManager reviews, SuggestionManager suggestions,
                     AIService ai, FileHandler files, String currentSemester) {
        this.users = users;
        this.items = items;
        this.reviews = reviews;
        this.suggestions = suggestions;
        this.ai = ai;
        this.files = files;
        this.currentSemester = currentSemester;
    }

    public void start() throws IOException {
        // TODO Member C:
        //   HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        //   server.createContext("/api/", this::handleApi);
        //   server.createContext("/", this::handleStatic);
        //   server.start();
        throw new UnsupportedOperationException("TODO start");
    }

    /**
     * Routes by method + path. Wrap everything in try / catch (UMRateException e) -> send(ex, e.getHttpStatus(), JsonUtil.error(...)).
     *
     *   POST   /api/register                 matricNo, name, password    -> {ok}
     *   POST   /api/login                    matricNo, password          -> {token, name, role}
     *   POST   /api/logout                                               -> {ok}
     *   GET    /api/items?category=CAFE&sort=rating                       -> [{id, name, avgScore, reviewCount}]
     *   GET    /api/search?q=kk12                                         -> same as above
     *   GET    /api/items/{id}                                            -> {id, name, category, criteria[4], criteriaAvg[4], avgScore, distribution[5], reviewCount}
     *   GET    /api/items/{id}/reviews?page=1&size=8                      -> {reviews: [{id, reviewer, scores[4], comment, date, helpful}], total}
     *   GET    /api/items/{id}/summary                                    -> {pros, cons, verdict} or {error}
     *   POST   /api/reviews                  itemId, scores[4], comment (+ photo, R14)  -> {ok, status}
     *   PUT    /api/reviews/{id}             scores[4], comment          -> {ok}
     *   DELETE /api/reviews/{id}                                          -> {ok}
     *   POST   /api/reviews/{id}/helpful                                  -> {ok, helpful}   (R13)
     *   DELETE /api/reviews/{id}/helpful                                  -> {ok, helpful}   (R13)
     *   POST   /api/reviews/{id}/report      reason                      -> {ok}             (R15)
     *   GET    /api/me/reviews                                            -> own reviews
     *   GET    /api/photos/{reviewId}                                     -> {photo}          (R14 only)
     *   POST / PUT / DELETE /api/admin/items[/{id}]                       -> {ok}
     *   GET    /api/admin/flagged                                         -> AI-flagged reviews + reported reviews
     *   POST   /api/admin/flagged/{id}       action: approve | delete    -> {ok}   (for a reported review: approve = keep it)
     *   GET    /api/reviews/latest?page=1&size=8                          -> {reviews: [...], total}   (home feed, newest first)
     *   POST   /api/suggestions              category, name, details     -> {ok, id, supporters}  (R17, signed in only)
     *   GET    /api/me/suggestions                                        -> [{id, category, name, status, itemId, reason, date}]
     *   GET    /api/admin/suggestions                                     -> WAITING ones, most supporters first
     *   POST   /api/admin/suggestions/{id}   action: added (itemId) | rejected (reason)   -> {ok}
     *
     * R16: for a PARTY item, the three GET item routes (list by category, one item, its reviews) call
     * requireUser() first, so a guest gets NotLoggedInException (401). Search leaves parties out for guests.
     *
     * Paging: the frontend asks for 8 reviews at a time and loads the next page about one screen before the
     * bottom. page starts at 1; reply with the slice plus total so the page knows when it has everything.
     *
     * After every change, save the matching file(s) with FileHandler.
     */
    private void handleApi(HttpExchange ex) throws IOException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO handleApi");
    }

    /** Serves web/index.html, css, js and images. Never serve anything outside web/. */
    private void handleStatic(HttpExchange ex) throws IOException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO handleStatic");
    }

    /** Creates a random token (java.security.SecureRandom), stores a Session, returns the token. */
    private String createSession(User user) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO createSession");
    }

    /** Reads "Authorization: <token>" and finds its Session. R1: throws NotLoggedInException when missing. */
    private User requireUser(HttpExchange ex) throws NotLoggedInException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO requireUser");
    }

    /** Writes a JSON response with the given HTTP status (UTF-8, Content-Type: application/json). */
    private void send(HttpExchange ex, int status, String json) throws IOException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO send");
    }

    /** Reads the whole request body as a UTF-8 string. */
    private String readBody(HttpExchange ex) throws IOException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO readBody");
    }
}
