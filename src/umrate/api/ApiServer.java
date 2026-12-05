package umrate.api;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.LocalDate;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import umrate.ai.AIService;
import umrate.exception.AISummaryUnavailableException;
import umrate.exception.ApiRouteNotFoundException;
import umrate.exception.DuplicateUserException;
import umrate.exception.InvalidEmailException;
import umrate.exception.InvalidMatricException;
import umrate.exception.NotLoggedInException;
import umrate.exception.PhotoNotFoundException;
import umrate.exception.ReviewNotFoundException;
import umrate.exception.UMRateException;
import umrate.exception.UnauthorizedActionException;
import umrate.mail.Mailer;
import umrate.manager.ItemManager;
import umrate.manager.OtpManager;
import umrate.manager.ReviewManager;
import umrate.manager.SuggestionManager;
import umrate.manager.UserManager;
import umrate.model.Cafe;
import umrate.model.Course;
import umrate.model.RateableItem;
import umrate.model.Review;
import umrate.model.Session;
import umrate.model.StudentParty;
import umrate.model.StudySpot;
import umrate.model.Suggestion;
import umrate.model.User;
import umrate.storage.FileHandler;

/**
 * Connects the web frontend to the Java backend and serves frontend files.
 * API exceptions are converted into JSON responses in one place.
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
    private final OtpManager otps = new OtpManager();   // 6-digit sign-up codes
    private final Mailer mailer = new Mailer();         // emails the codes (or prints them in demo mode)

    private Session[] sessions = new Session[MAX_SESSIONS];
    private int sessionCount = 0;

    public ApiServer(
            UserManager users,
            ItemManager items,
            ReviewManager reviews,
            SuggestionManager suggestions,
            AIService ai,
            FileHandler files,
            String currentSemester) {
        this.users = users;
        this.items = items;
        this.reviews = reviews;
        this.suggestions = suggestions;
        this.ai = ai;
        this.files = files;
        this.currentSemester = currentSemester;
    }

    public void start() throws IOException {
        // Create the HTTP server and register API and static-file handlers.
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/", this::handleApi);
        server.createContext("/", this::handleStatic);
        server.start();

        System.out.println("UM-Rate server started at http://localhost:" + PORT);
    }

    /** The Siswamail address is the matric number itself, e.g. 25012345@siswa.um.edu.my */
    private static void checkOwnSiswamail(String matricNo, String email) throws InvalidEmailException {
        String expected = (matricNo == null ? "" : matricNo.trim()) + "@siswa.um.edu.my";
        if (email == null || !email.trim().equalsIgnoreCase(expected)) {
            throw new InvalidEmailException("Use your own Siswamail: " + expected);
        }
    }

    private void handleApi(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();

        try {
            if ("POST".equals(method) && "/api/register/otp".equals(path)) {
                // Step 1 of sign-up: email a 6-digit code to the student's own Siswamail.
                String body = readBody(ex);
                String matricNo = JsonUtil.getString(body, "matricNo");
                String email = JsonUtil.getString(body, "email");

                if (matricNo == null || !matricNo.trim().matches("\\d{8}")) {
                    throw new InvalidMatricException();
                }
                checkOwnSiswamail(matricNo, email);
                UserManager.checkNewAccount(
                        JsonUtil.getString(body, "name"),
                        JsonUtil.getString(body, "password"));
                if (users.findByMatric(matricNo.trim()) != null) {
                    throw new DuplicateUserException();
                }

                String code = otps.issue(email);
                boolean emailed = mailer.sendCode(email.trim().toLowerCase(), code);

                send(ex, 200, "{\"ok\":true,\"emailed\":" + emailed + "}");
                return;
            }

            if ("POST".equals(method) && "/api/register".equals(path)) {
                // Step 2: create the account only if the code from the email is right.
                String body = readBody(ex);
                String matricNo = JsonUtil.getString(body, "matricNo");
                String name = JsonUtil.getString(body, "name");
                String password = JsonUtil.getString(body, "password");
                String email = JsonUtil.getString(body, "email");
                String otp = JsonUtil.getString(body, "otp");

                checkOwnSiswamail(matricNo, email);
                otps.verify(email, otp);

                User created = users.register(matricNo, name, password);
                created.setEmail(email);
                files.saveUsers(users);
                otps.consume(email);

                send(ex, 200, "{\"ok\":true}");
                return;
            }

            if ("POST".equals(method) && "/api/login".equals(path)) {
                String body = readBody(ex);
                String matricNo = JsonUtil.getString(body, "matricNo");
                String password = JsonUtil.getString(body, "password");

                if (!UserManager.isValidMatric(matricNo)) {
                    throw new InvalidMatricException();
                }

                User user = users.login(matricNo, password);
                String token = createSession(user);

                send(ex, 200, "{"
                        + JsonUtil.field("token", token) + ","
                        + JsonUtil.field("name", user.getName()) + ","
                        + JsonUtil.field("role", user.getRole())
                        + "}");
                return;
            }

            if ("POST".equals(method) && "/api/logout".equals(path)) {
                requireUser(ex);
                removeSession(ex);
                send(ex, 200, "{\"ok\":true}");
                return;
            }

            if ("GET".equals(method) && "/api/items".equals(path)) {
                User user = optionalUser(ex);
                String category = categoryFromClient(
                        queryParam(ex, "category"));
                String sort = queryParam(ex, "sort");

                RateableItem[] result;
                if (category != null) {
                    if ("PARTY".equals(category) && user == null) {
                        throw new NotLoggedInException();
                    }
                    result = items.listByCategory(category);
                } else {
                    result = new RateableItem[items.getItemCount()];
                    System.arraycopy(
                            items.getItems(), 0, result, 0, result.length);
                    // Guests get the party names only: itemListJson hides their scores (R16).
                }

                if ("rating".equalsIgnoreCase(sort)) {
                    items.sortByRating(result, reviews);
                }

                send(ex, 200, itemListJson(result, user));
                return;
            }

            if ("GET".equals(method) && "/api/search".equals(path)) {
                User user = optionalUser(ex);
                String query = queryParam(ex, "q");
                RateableItem[] found = items.search(query);
                Review[] foundReviews = reviews.searchReviews(query, found);
                int hidden = 0;

                // Guests must not see party listings or party reviews in search results (R16).
                RateableItem[] result = found;
                if (user == null) {
                    result = withoutParties(found);
                    hidden = found.length - result.length;
                    Review[] open = withoutPartyReviews(foundReviews);
                    hidden += foundReviews.length - open.length;
                    foundReviews = open;
                }
                items.sortByRating(result, reviews);

                send(ex, 200, "{\"items\":" + itemListJson(result, user)
                        + ",\"reviews\":" + reviewArrayJson(foundReviews, user)
                        + ",\"hiddenParties\":" + hidden + "}");
                return;
            }

            if ("GET".equals(method)
                    && "/api/reviews/latest".equals(path)) {
                User user = optionalUser(ex);
                int page = queryInt(ex, "page", 1);
                int size = queryInt(ex, "size", 8);

                if (page < 1 || size < 1) {
                    throw new IllegalArgumentException(
                            "Page and size must be positive");
                }

                RateableItem[] allItems = items.getItems();
                int itemCount = items.getItemCount();
                int total = 0;

                for (int i = 0; i < itemCount; i++) {
                    RateableItem item = allItems[i];
                    if (user == null
                            && "PARTY".equals(item.getCategory())) {
                        continue;
                    }
                    total += reviews.reviewsForItem(
                            item.getId(), true).length;
                }

                Review[] latest = new Review[total];
                int index = 0;

                for (int i = 0; i < itemCount; i++) {
                    RateableItem item = allItems[i];
                    if (user == null
                            && "PARTY".equals(item.getCategory())) {
                        continue;
                    }

                    Review[] itemReviews =
                            reviews.reviewsForItem(item.getId(), true);
                    for (Review review : itemReviews) {
                        latest[index++] = review;
                    }
                }

                // Sort reviews from newest to oldest by their date string.
                for (int i = 0; i < latest.length - 1; i++) {
                    for (int j = 0; j < latest.length - 1 - i; j++) {
                        if (latest[j].getDate().compareTo(
                                latest[j + 1].getDate()) < 0) {
                            Review temp = latest[j];
                            latest[j] = latest[j + 1];
                            latest[j + 1] = temp;
                        }
                    }
                }

                send(ex, 200, pagedReviewsJson(latest, page, size, user));
                return;
            }

            if ("GET".equals(method)
                    && path.startsWith("/api/items/")
                    && path.endsWith("/reviews")) {
                String itemId = path.substring(
                        "/api/items/".length(),
                        path.length() - "/reviews".length());

                RateableItem item = items.findById(itemId);
                if ("PARTY".equals(item.getCategory())) {
                    requireUser(ex);
                }
                User viewer = optionalUser(ex);

                int page = queryInt(ex, "page", 1);
                int size = queryInt(ex, "size", 8);
                if (page < 1 || size < 1) {
                    throw new IllegalArgumentException(
                            "Page and size must be positive");
                }

                Review[] itemReviews =
                        reviews.reviewsForItem(itemId, true);
                send(ex, 200, pagedReviewsJson(
                        itemReviews, page, size, viewer));
                return;
            }

            if ("GET".equals(method)
                    && path.startsWith("/api/items/")
                    && path.endsWith("/summary")) {
                String itemId = path.substring(
                        "/api/items/".length(),
                        path.length() - "/summary".length());

                RateableItem item = items.findById(itemId);
                if ("PARTY".equals(item.getCategory())) {
                    requireUser(ex);
                }

                Review[] itemReviews =
                        reviews.reviewsForItem(itemId, true);
                int reviewCount = itemReviews.length;

                if (reviewCount < 3) {
                    throw new AISummaryUnavailableException(
                            "At least 3 visible reviews are needed for a summary");
                }

                String[] summary =
                        files.loadSummary(itemId, reviewCount);

                if (summary == null) {
                    summary = ai.summarise(
                            item,
                            reviews.criteriaAverages(item),
                            itemReviews);

                    if (summary == null || summary.length < 3) {
                        throw new AISummaryUnavailableException();
                    }

                    files.saveSummary(itemId, reviewCount, summary);
                }

                send(ex, 200, "{"
                        + JsonUtil.field("pros", summary[0]) + ","
                        + JsonUtil.field("cons", summary[1]) + ","
                        + JsonUtil.field("verdict", summary[2])
                        + "}");
                return;
            }

            if ("GET".equals(method)
                    && path.startsWith("/api/photos/")) {
                String reviewId =
                        path.substring("/api/photos/".length());

                Review review;
                try {
                    review = findReview(reviewId);
                } catch (ReviewNotFoundException e) {
                    throw new PhotoNotFoundException();
                }
                if (!Review.VISIBLE.equals(review.getStatus())
                        || review.getPhotoFile() == null
                        || review.getPhotoFile().isEmpty()) {
                    throw new PhotoNotFoundException();
                }

                RateableItem item = items.findById(review.getItemId());
                if ("PARTY".equals(item.getCategory())) {
                    requireUser(ex);
                }

                String photo = files.loadPhoto(reviewId);

                send(ex, 200, "{"
                        + JsonUtil.field("photo", photo)
                        + "}");
                return;
            }

            if ("POST".equals(method) && "/api/reviews".equals(path)) {
                User user = requireUser(ex);
                String body = readBody(ex);

                String itemId = JsonUtil.getString(body, "itemId");
                int[] scores = JsonUtil.getIntArray(body, "scores");
                String comment = JsonUtil.getString(body, "comment");
                String photoBase64 =
                        JsonUtil.getString(body, "photo");

                RateableItem item = items.findById(itemId);

                // The review manager validates the data URI and returns its assigned review ID.
                Review review = reviews.addReview(
                        user,
                        item,
                        scores,
                        comment,
                        photoBase64,
                        currentSemester,
                        ai);

                if (photoBase64 != null
                        && !photoBase64.trim().isEmpty()) {
                    files.savePhoto(review.getId(), photoBase64);
                }
                files.saveReviews(reviews);

                send(ex, 200, "{"
                        + "\"ok\":true,"
                        + JsonUtil.field("status", review.getStatus())
                        + "}");
                return;
            }

            if ("GET".equals(method)
                    && "/api/me/reviews".equals(path)) {
                User user = requireUser(ex);
                Review[] ownReviews =
                        reviews.reviewsByUser(user.getMatricNo());

                send(ex, 200, reviewArrayJson(ownReviews, user));
                return;
            }

            if (path.startsWith("/api/reviews/")) {
                String remainder =
                        path.substring("/api/reviews/".length());
                String[] parts = remainder.split("/");

                if (parts.length == 1 && !parts[0].isEmpty()) {
                    String reviewId = parts[0];

                    if ("PUT".equals(method)) {
                        User user = requireUser(ex);
                        String body = readBody(ex);
                        int[] scores =
                                JsonUtil.getIntArray(body, "scores");
                        String comment =
                                JsonUtil.getString(body, "comment");

                        reviews.editReview(
                                user, reviewId, scores, comment, ai);
                        files.saveReviews(reviews);

                        send(ex, 200, "{\"ok\":true}");
                        return;
                    }

                    if ("DELETE".equals(method)) {
                        User user = requireUser(ex);
                        reviews.deleteReview(user, reviewId);
                        files.saveReviews(reviews);
                        files.saveVotes(reviews);
                        files.saveReports(reviews);

                        send(ex, 200, "{\"ok\":true}");
                        return;
                    }
                }

                if (parts.length == 2
                        && "helpful".equals(parts[1])) {
                    User user = requireUser(ex);
                    String reviewId = parts[0];

                    if ("POST".equals(method)) {
                        reviews.addVote(
                                reviewId, user.getMatricNo());
                        files.saveVotes(reviews);

                        send(ex, 200, "{"
                                + "\"ok\":true,"
                                + "\"helpful\":"
                                + reviews.helpfulCount(reviewId)
                                + "}");
                        return;
                    }

                    if ("DELETE".equals(method)) {
                        reviews.removeVote(
                                reviewId, user.getMatricNo());
                        files.saveVotes(reviews);

                        send(ex, 200, "{"
                                + "\"ok\":true,"
                                + "\"helpful\":"
                                + reviews.helpfulCount(reviewId)
                                + "}");
                        return;
                    }
                }

                if (parts.length == 2
                        && "report".equals(parts[1])
                        && "POST".equals(method)) {
                    User user = requireUser(ex);
                    String body = readBody(ex);
                    String reason =
                            JsonUtil.getString(body, "reason");

                    reviews.addReport(
                            parts[0], user.getMatricNo(), reason);
                    files.saveReports(reviews);

                    send(ex, 200, "{\"ok\":true}");
                    return;
                }
            }

            if ("POST".equals(method)
                    && "/api/suggestions".equals(path)) {
                User user = requireUser(ex);
                String body = readBody(ex);

                String category = categoryFromClient(
                        JsonUtil.getString(body, "category"));
                String name = JsonUtil.getString(body, "name");
                String details =
                        JsonUtil.getString(body, "details");

                Suggestion suggestion = suggestions.addSuggestion(
                        user,
                        category,
                        name,
                        details,
                        LocalDate.now().toString(),
                        items);

                files.saveSuggestions(suggestions);

                send(ex, 200, "{"
                        + "\"ok\":true,"
                        + JsonUtil.field("id", suggestion.getId()) + ","
                        + "\"supporters\":"
                        + suggestion.getSupporterCount()
                        + "}");
                return;
            }

            if ("GET".equals(method)
                    && "/api/me/suggestions".equals(path)) {
                User user = requireUser(ex);
                Suggestion[] ownSuggestions =
                        suggestions.listByStudent(
                                user.getMatricNo());

                send(ex, 200, suggestionsJson(ownSuggestions));
                return;
            }

            if (path.startsWith("/api/admin/")) {
                User admin = requireAdmin(ex);

                if ("POST".equals(method)
                        && "/api/admin/items".equals(path)) {
                    String body = readBody(ex);
                    String category = categoryFromClient(
                            JsonUtil.getString(body, "category"));

                    if (category == null) {
                        throw new IllegalArgumentException(
                                "Item category is required");
                    }

                    String id = items.nextId(category);
                    RateableItem newItem;

                    if ("COURSE".equals(category)) {
                        // "WIA2005 Algorithm Design": the first word is the code when no code is sent.
                        String code = JsonUtil.getString(body, "code");
                        String title = JsonUtil.getString(body, "name");
                        if ((code == null || code.trim().isEmpty()) && title != null) {
                            String trimmed = title.trim();
                            int space = trimmed.indexOf(' ');
                            code = space < 0 ? trimmed : trimmed.substring(0, space);
                            title = space < 0 ? "" : trimmed.substring(space + 1).trim();
                        }
                        newItem = new Course(
                                id,
                                code == null ? "" : code.trim().toUpperCase(),
                                title,
                                JsonUtil.getString(body, "faculty"),
                                JsonUtil.getString(body, "department"),
                                parseBodyInt(body, "credits"));
                    } else if ("CAFE".equals(category)) {
                        newItem = new Cafe(
                                id,
                                JsonUtil.getString(body, "name"),
                                JsonUtil.getString(body, "description"),
                                JsonUtil.getString(body, "location"));
                    } else if ("STUDYSPOT".equals(category)) {
                        newItem = new StudySpot(
                                id,
                                JsonUtil.getString(body, "name"),
                                JsonUtil.getString(body, "description"),
                                JsonUtil.getString(body, "location"));
                    } else if ("PARTY".equals(category)) {
                        newItem = new StudentParty(
                                id,
                                JsonUtil.getString(body, "name"),
                                JsonUtil.getString(body, "description"));
                    } else {
                        throw new IllegalArgumentException(
                                "Unknown item category");
                    }

                    if (!(newItem instanceof Course)) {
                        addPlaceFacts(newItem,
                                JsonUtil.getString(body, "location"),
                                JsonUtil.getString(body, "description"));
                    }

                    items.addItem(newItem, admin);
                    files.saveItems(items);
                    files.saveDetails(items);

                    send(ex, 200, "{"
                            + "\"ok\":true,"
                            + JsonUtil.field("id", id)
                            + "}");
                    return;
                }

                if (path.startsWith("/api/admin/items/")) {
                    String id = path.substring(
                            "/api/admin/items/".length());

                    if ("PUT".equals(method) && !id.isEmpty()) {
                        String body = readBody(ex);
                        RateableItem item = items.findById(id);
                        item.setName(
                                JsonUtil.getString(body, "name"));
                        files.saveItems(items);
                    files.saveDetails(items);

                        send(ex, 200, "{\"ok\":true}");
                        return;
                    }

                    if ("DELETE".equals(method) && !id.isEmpty()) {
                        items.deleteItem(id, admin);
                        files.saveItems(items);
                    files.saveDetails(items);

                        send(ex, 200, "{\"ok\":true}");
                        return;
                    }
                }

                if ("GET".equals(method)
                        && "/api/admin/flagged".equals(path)) {
                    send(ex, 200,
                            adminQueueJson(adminReviewQueue(), admin));
                    return;
                }

                if (path.startsWith("/api/admin/flagged/")
                        && "POST".equals(method)) {
                    String reviewId = path.substring(
                            "/api/admin/flagged/".length());
                    String body = readBody(ex);
                    String action =
                            JsonUtil.getString(body, "action");

                    Review review = findReview(reviewId);

                    if ("approve".equalsIgnoreCase(action)) {
                        if (Review.FLAGGED.equals(review.getStatus())) {
                            reviews.handleFlagged(
                                    admin, reviewId, true);
                        }
                        reviews.clearReports(admin, reviewId);
                    } else if ("delete".equalsIgnoreCase(action)) {
                        reviews.deleteReview(admin, reviewId);
                    } else {
                        throw new IllegalArgumentException(
                                "Action must be approve or delete");
                    }

                    files.saveReviews(reviews);
                    files.saveVotes(reviews);
                    files.saveReports(reviews);

                    send(ex, 200, "{\"ok\":true}");
                    return;
                }

                if ("GET".equals(method)
                        && "/api/admin/suggestions".equals(path)) {
                    send(ex, 200, suggestionsJson(
                            suggestions.listWaiting()));
                    return;
                }

                if (path.startsWith("/api/admin/suggestions/")
                        && "POST".equals(method)) {
                    String suggestionId = path.substring(
                            "/api/admin/suggestions/".length());
                    String body = readBody(ex);
                    String action =
                            JsonUtil.getString(body, "action");

                    if ("added".equalsIgnoreCase(action)) {
                        String itemId =
                                JsonUtil.getString(body, "itemId");
                        suggestions.markAdded(
                                suggestionId, itemId, admin);
                    } else if ("rejected".equalsIgnoreCase(action)) {
                        String reason =
                                JsonUtil.getString(body, "reason");
                        suggestions.reject(
                                suggestionId, reason, admin);
                    } else {
                        throw new IllegalArgumentException(
                                "Action must be added or rejected");
                    }

                    files.saveSuggestions(suggestions);

                    send(ex, 200, "{\"ok\":true}");
                    return;
                }
            }

            if ("GET".equals(method)
                    && path.startsWith("/api/items/")) {
                String itemId =
                        path.substring("/api/items/".length());

                if (!itemId.isEmpty()
                        && itemId.indexOf('/') < 0) {
                    RateableItem item = items.findById(itemId);

                    if ("PARTY".equals(item.getCategory())) {
                        requireUser(ex);
                    }

                    double[] averages =
                            reviews.criteriaAverages(item);
                    int[] distribution =
                            reviews.distribution(item);
                    int reviewCount =
                            reviews.reviewsForItem(
                                    item.getId(), true).length;

                    send(ex, 200, "{"
                            + JsonUtil.field("id", item.getId()) + ","
                            + JsonUtil.field("name", item.getName()) + ","
                            + JsonUtil.field(
                            "category", item.getCategory()) + ","
                            + "\"criteria\":"
                            + stringArrayJson(item.getCriteria()) + ","
                            + "\"criteriaAvg\":"
                            + doubleArrayJson(averages) + ","
                            + JsonUtil.field(
                            "avgScore",
                            reviews.overallAverage(item)) + ","
                            + "\"distribution\":"
                            + intArrayJson(distribution) + ","
                            + "\"reviewCount\":"
                            + reviewCount
                            + "}");
                    return;
                }
            }

            throw new ApiRouteNotFoundException(
                    "API route not found: " + method + " " + path);
        } catch (UMRateException e) {
            send(ex, e.getHttpStatus(),
                    errorJson(
                            e.getMessage(),
                            e.getClass().getSimpleName()));
        } catch (IllegalArgumentException e) {
            send(ex, 400,
                    errorJson(
                            e.getMessage(),
                            "InvalidInputException"));
        }
    }

    private void handleStatic(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();

        if (!"GET".equalsIgnoreCase(method)
                && !"HEAD".equalsIgnoreCase(method)) {
            sendBytes(
                    ex,
                    405,
                    "text/plain; charset=utf-8",
                    "Method not allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }

        String requestPath = ex.getRequestURI().getPath();
        if (requestPath == null || requestPath.equals("/")) {
            requestPath = "/index.html";
        }

        // Resolve the request under web/ and reject paths outside that directory.
        String relativePath = requestPath.startsWith("/")
                ? requestPath.substring(1)
                : requestPath;

        Path webRoot = Paths.get(WEB_DIR).toAbsolutePath().normalize();
        Path file = webRoot.resolve(relativePath).normalize();

        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            sendBytes(
                    ex,
                    404,
                    "text/plain; charset=utf-8",
                    "File not found".getBytes(StandardCharsets.UTF_8));
            return;
        }

        String contentType = contentTypeFor(file);
        byte[] body = Files.readAllBytes(file);

        if ("HEAD".equalsIgnoreCase(method)) {
            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.sendResponseHeaders(200, -1);
            ex.close();
            return;
        }

        sendBytes(ex, 200, contentType, body);
    }

    private String createSession(User user) {
        // Remove the oldest session when the fixed-size array is full.
        if (sessionCount >= MAX_SESSIONS) {
            for (int i = 0; i < sessionCount - 1; i++) {
                sessions[i] = sessions[i + 1];
            }
            sessions[sessionCount - 1] = null;
            sessionCount--;
        }

        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        String token;

        // Generate a token and make sure it is not already in use.
        do {
            random.nextBytes(bytes);
            token = toHex(bytes);
        } while (findSession(token) >= 0);

        sessions[sessionCount] = new Session(token, user);
        sessionCount++;

        return token;
    }

    private User requireUser(HttpExchange ex)
            throws NotLoggedInException {
        String authorization =
                ex.getRequestHeaders().getFirst("Authorization");

        if (authorization == null
                || authorization.trim().isEmpty()) {
            throw new NotLoggedInException();
        }

        String token = authorization.trim();
        if (token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length()).trim();
        }

        int index = findSession(token);
        if (index < 0) {
            throw new NotLoggedInException();
        }

        return sessions[index].getUser();
    }

    private User requireAdmin(HttpExchange ex)
            throws NotLoggedInException, UnauthorizedActionException {
        User user = requireUser(ex);

        if (!user.canManage()) {
            throw new UnauthorizedActionException();
        }

        return user;
    }

    private User optionalUser(HttpExchange ex) {
        try {
            return requireUser(ex);
        } catch (NotLoggedInException e) {
            return null;
        }
    }

    private void removeSession(HttpExchange ex) {
        String authorization =
                ex.getRequestHeaders().getFirst("Authorization");
        if (authorization == null) {
            return;
        }

        String token = authorization.trim();
        if (token.startsWith("Bearer ")) {
            token = token.substring("Bearer ".length()).trim();
        }

        int index = findSession(token);
        if (index < 0) {
            return;
        }

        for (int i = index; i < sessionCount - 1; i++) {
            sessions[i] = sessions[i + 1];
        }

        sessions[sessionCount - 1] = null;
        sessionCount--;
    }

    private int findSession(String token) {
        if (token == null) {
            return -1;
        }

        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i] != null
                    && sessions[i].getToken().equals(token)) {
                return i;
            }
        }

        return -1;
    }

    private String queryParam(HttpExchange ex, String name) {
        String query = ex.getRequestURI().getRawQuery();
        if (query == null || name == null) {
            return null;
        }

        String[] parts = query.split("&");
        for (String part : parts) {
            String[] pair = part.split("=", 2);
            String key = URLDecoder.decode(
                    pair[0], StandardCharsets.UTF_8);

            if (name.equals(key)) {
                String value = pair.length == 2 ? pair[1] : "";
                return URLDecoder.decode(
                        value, StandardCharsets.UTF_8);
            }
        }

        return null;
    }

    private int queryInt(
            HttpExchange ex,
            String name,
            int defaultValue) {
        String value = queryParam(ex, name);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid value for " + name);
        }
    }

    private String categoryFromClient(String category) {
        if (category == null || category.trim().isEmpty()) {
            return null;
        }

        String value = category.trim().toUpperCase();

        if ("SPOT".equals(value)) {
            return "STUDYSPOT";
        }

        if ("COURSE".equals(value)
                || "CAFE".equals(value)
                || "STUDYSPOT".equals(value)
                || "PARTY".equals(value)) {
            return value;
        }

        throw new IllegalArgumentException(
                "Unknown item category");
    }

    private RateableItem[] withoutParties(
            RateableItem[] source) {
        int count = 0;
        for (RateableItem item : source) {
            if (item != null
                    && !"PARTY".equals(item.getCategory())) {
                count++;
            }
        }

        RateableItem[] result = new RateableItem[count];
        int index = 0;
        for (RateableItem item : source) {
            if (item != null
                    && !"PARTY".equals(item.getCategory())) {
                result[index++] = item;
            }
        }

        return result;
    }

    /**
     * Items with everything the pages show, all worked out here in Java: overall score (polymorphic
     * calculateOverallScore), criteria averages, star distribution, score by semester, which quick
     * filters each item passes (polymorphic matchesFilter), plus the photo, facts and tags from details.txt.
     * Guests get parties as names only ("locked"), because party ratings are for UM students (R16).
     */
    private String itemListJson(RateableItem[] list, User viewer) {
        StringBuilder result = new StringBuilder("[");

        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                result.append(',');
            }

            RateableItem item = list[i];
            boolean locked = viewer == null && "PARTY".equals(item.getCategory());
            int reviewCount = locked ? 0 : reviews.reviewsForItem(item.getId(), true).length;
            double[] criteria = locked ? new double[4] : reviews.criteriaAverages(item);
            double overall = locked ? 0.0 : reviews.overallAverage(item);
            String[] semesters = locked ? new String[0] : reviews.ratedSemesters(item);
            double[] semesterScores = reviews.semesterScores(item, semesters);
            double trendChange = semesters.length >= 2
                    ? semesterScores[semesters.length - 1] - semesterScores[0] : 0.0;

            result.append("{")
                    .append(JsonUtil.field("id", item.getId())).append(',')
                    .append(JsonUtil.field("name", item.getName())).append(',')
                    .append(JsonUtil.field("category", item.getCategory())).append(',')
                    .append("\"locked\":").append(locked).append(',')
                    .append(JsonUtil.field("photo", item.getPhoto())).append(',')
                    .append(JsonUtil.field("avgScore", overall)).append(',')
                    .append("\"criteriaAvg\":").append(doubleArrayJson(criteria)).append(',')
                    .append("\"distribution\":")
                    .append(intArrayJson(locked ? new int[5] : reviews.distribution(item))).append(',')
                    .append("\"reviewCount\":").append(reviewCount).append(',');

            if (item instanceof Course) {
                Course course = (Course) item;
                result.append(JsonUtil.field("code", course.getCode())).append(',')
                        .append(JsonUtil.field("faculty", course.getFaculty())).append(',')
                        .append("\"departments\":").append(course.isForAllDepartments()
                                ? "\"ALL\"" : stringArrayJson(course.getDepartments(), course.getDepartments().length))
                        .append(',')
                        .append("\"credits\":").append(course.getCredits()).append(',')
                        .append("\"year\":").append(course.getYear()).append(',');
            } else {
                result.append(JsonUtil.field("code", "")).append(',');
            }

            // facts: [["Price","RM5 to RM10"], ...]
            result.append("\"facts\":[");
            for (int f = 0; f < item.getFactCount(); f++) {
                if (f > 0) {
                    result.append(',');
                }
                result.append("[\"").append(JsonUtil.escape(item.getFactKeys()[f])).append("\",\"")
                        .append(JsonUtil.escape(item.getFactValues()[f])).append("\"]");
            }
            result.append("],");

            // score by semester: [["2025/2026-S2",3.5], ...]
            result.append("\"trend\":[");
            for (int t = 0; t < semesters.length; t++) {
                if (t > 0) {
                    result.append(',');
                }
                result.append("[\"").append(JsonUtil.escape(semesters[t])).append("\",")
                        .append(Math.round(semesterScores[t] * 100) / 100.0).append(']');
            }
            result.append("],");

            // the quick filters this item passes, decided by the subclass
            String[] filters = item.getFilters();
            String[] passed = new String[filters.length];
            int passedCount = 0;
            for (int f = 0; f < filters.length; f++) {
                if (!locked && item.matchesFilter(filters[f], criteria, overall, reviewCount, trendChange)) {
                    passed[passedCount] = filters[f];
                    passedCount++;
                }
            }
            result.append("\"filters\":").append(stringArrayJson(passed, passedCount)).append("}");
        }

        return result.append(']').toString();
    }

    private static String stringArrayJson(String[] values, int count) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append('"').append(JsonUtil.escape(values[i])).append('"');
        }
        return out.append(']').toString();
    }

    /** Search results for guests: no reviews of parties. */
    private Review[] withoutPartyReviews(Review[] list) {
        int count = 0;
        for (int i = 0; i < list.length; i++) {
            if (!isPartyReview(list[i])) {
                count++;
            }
        }
        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < list.length; i++) {
            if (!isPartyReview(list[i])) {
                result[out++] = list[i];
            }
        }
        return result;
    }

    private boolean isPartyReview(Review review) {
        try {
            return "PARTY".equals(items.findById(review.getItemId()).getCategory());
        } catch (UMRateException e) {
            return false;
        }
    }

    private String pagedReviewsJson(
            Review[] allReviews,
            int page,
            int size,
            User viewer) {
        long startLong = (long) (page - 1) * size;
        int start = startLong >= allReviews.length
                ? allReviews.length
                : (int) startLong;
        int end = Math.min(start + size, allReviews.length);

        StringBuilder result = new StringBuilder("{\"reviews\":[");
        for (int i = start; i < end; i++) {
            if (i > start) {
                result.append(',');
            }
            result.append(reviewJson(allReviews[i], viewer));
        }

        result.append("],\"total\":")
                .append(allReviews.length)
                .append('}');

        return result.toString();
    }

    private String reviewArrayJson(Review[] reviewList, User viewer) {
        StringBuilder result = new StringBuilder("[");

        for (int i = 0; i < reviewList.length; i++) {
            if (i > 0) {
                result.append(',');
            }
            result.append(reviewJson(reviewList[i], viewer));
        }

        return result.append(']').toString();
    }

    /**
     * One review as JSON. viewer is the signed-in user (or null for a guest): it decides the
     * mine / voted / reported flags, so the page can show "You", a pressed Helpful button and "Reported".
     */
    private String reviewJson(Review review, User viewer) {
        String viewerMatric = viewer == null ? null : viewer.getMatricNo();
        boolean mine = viewerMatric != null
                && viewerMatric.equals(review.getMatricNo());
        boolean voted = viewerMatric != null
                && hasVoted(review.getId(), viewerMatric);
        boolean reported = viewerMatric != null
                && hasReported(review.getId(), viewerMatric);
        boolean hasPhoto = review.getPhotoFile() != null
                && !review.getPhotoFile().isEmpty();

        String base = reviewJson(review);
        return base.substring(0, base.length() - 1) + ","
                + JsonUtil.field("itemId", review.getItemId()) + ","
                + JsonUtil.field("semester", review.getSemester()) + ","
                + JsonUtil.field("status", review.getStatus()) + ","
                + "\"photo\":" + hasPhoto + ","
                + "\"mine\":" + mine + ","
                + "\"voted\":" + voted + ","
                + "\"reported\":" + reported
                + "}";
    }

    /** True when this student already marked this review as helpful. */
    private boolean hasVoted(String reviewId, String matricNo) {
        String[] ids = reviews.getVoteReviewIds();
        String[] matrics = reviews.getVoteMatrics();
        for (int i = 0; i < reviews.getVoteCount(); i++) {
            if (reviewId.equals(ids[i]) && matricNo.equals(matrics[i])) {
                return true;
            }
        }
        return false;
    }

    /** True when this student already reported this review. */
    private boolean hasReported(String reviewId, String matricNo) {
        String[] ids = reviews.getReportReviewIds();
        String[] matrics = reviews.getReportMatrics();
        for (int i = 0; i < reviews.getReportCount(); i++) {
            if (reviewId.equals(ids[i]) && matricNo.equals(matrics[i])) {
                return true;
            }
        }
        return false;
    }

    /**
     * The moderation desk list: each review plus where it came from.
     * source = AI when moderation flagged it (still hidden), REPORT when students reported a public review.
     */
    private String adminQueueJson(Review[] queue, User admin) {
        StringBuilder result = new StringBuilder("[");
        String[] ids = reviews.getReportReviewIds();
        String[] reasons = reviews.getReportReasons();

        for (int i = 0; i < queue.length; i++) {
            Review review = queue[i];
            boolean flagged = Review.FLAGGED.equals(review.getStatus());
            String reason = "";

            if (flagged) {
                reason = "AI moderation flagged a serious claim with no evidence given";
            } else {
                for (int k = 0; k < reviews.getReportCount(); k++) {
                    if (review.getId().equals(ids[k])
                            && reasons[k] != null
                            && reason.indexOf(reasons[k]) < 0) {
                        reason = reason.isEmpty()
                                ? reasons[k]
                                : reason + "; " + reasons[k];
                    }
                }
            }

            String base = reviewJson(review, admin);
            if (i > 0) {
                result.append(',');
            }
            result.append(base, 0, base.length() - 1)
                    .append(',')
                    .append(JsonUtil.field("source", flagged ? "AI" : "REPORT"))
                    .append(',')
                    .append(JsonUtil.field("reason", reason))
                    .append('}');
        }

        return result.append(']').toString();
    }

    private String reviewJson(Review review) {
        User reviewer = users.findByMatric(review.getMatricNo());
        RateableItem item = null;

        try {
            item = items.findById(review.getItemId());
        } catch (UMRateException e) {
            // Keep the review response available if its item was removed.
        }

        String reviewerName = reviewer == null
                ? review.getMatricNo()
                : reviewer.getName();

        if (item != null) {
            reviewerName =
                    item.getReviewerDisplayName(reviewerName);
        }

        return "{"
                + JsonUtil.field("id", review.getId()) + ","
                + JsonUtil.field("reviewer", reviewerName) + ","
                + JsonUtil.field("scores", review.getScores()) + ","
                + JsonUtil.field("overall", item == null ? 0.0
                        : item.calculateOverallScore(review.getScores())) + ","   // polymorphic
                + JsonUtil.field("comment", review.getComment()) + ","
                + JsonUtil.field("date", review.getDate()) + ","
                + "\"helpful\":"
                + reviews.helpfulCount(review.getId())
                + "}";
    }

    /**
     * A new cafe, study spot or party shows its location and description on its page
     * as facts, saved in details.txt like the facts of the sample listings.
     */
    private static void addPlaceFacts(RateableItem item, String location, String description) {
        if (location != null && !location.trim().isEmpty()) {
            item.addFact("Location", location);
        }
        if (description != null && !description.trim().isEmpty()) {
            item.addFact("About", description);
        }
    }

    private Review findReview(String reviewId)
            throws ReviewNotFoundException {
        Review[] allReviews = reviews.getReviews();
        for (int i = 0; i < reviews.getReviewCount(); i++) {
            if (allReviews[i] != null
                    && allReviews[i].getId().equals(reviewId)) {
                return allReviews[i];
            }
        }
        throw new ReviewNotFoundException("Review not found: " + reviewId);
    }

    private Review[] adminReviewQueue() {
        Review[] allReviews = reviews.getReviews();
        int count = 0;

        for (int i = 0; i < reviews.getReviewCount(); i++) {
            if (isReported(allReviews[i].getId())
                    || Review.FLAGGED.equals(
                    allReviews[i].getStatus())) {
                count++;
            }
        }

        Review[] result = new Review[count];
        int out = 0;
        for (int i = 0; i < reviews.getReviewCount(); i++) {
            if (isReported(allReviews[i].getId())
                    || Review.FLAGGED.equals(
                    allReviews[i].getStatus())) {
                result[out++] = allReviews[i];
            }
        }

        return result;
    }

    private boolean isReported(String reviewId) {
        String[] reportIds = reviews.getReportReviewIds();
        for (int i = 0; i < reviews.getReportCount(); i++) {
            if (reviewId.equals(reportIds[i])) {
                return true;
            }
        }
        return false;
    }

    private String suggestionsJson(Suggestion[] list) {
        StringBuilder result = new StringBuilder("[");

        for (int i = 0; i < list.length; i++) {
            if (i > 0) {
                result.append(',');
            }

            Suggestion suggestion = list[i];
            result.append("{")
                    .append(JsonUtil.field(
                            "id", suggestion.getId())).append(',')
                    .append(JsonUtil.field(
                            "category", suggestion.getCategory())).append(',')
                    .append(JsonUtil.field(
                            "name", suggestion.getName())).append(',')
                    .append(JsonUtil.field(
                            "details", suggestion.getDetails())).append(',')
                    .append(JsonUtil.field(
                            "status", suggestion.getStatus())).append(',')
                    .append(JsonUtil.field(
                            "itemId", suggestion.getItemId())).append(',')
                    .append(JsonUtil.field(
                            "reason", suggestion.getReason())).append(',')
                    .append(JsonUtil.field(
                            "date", suggestion.getDate())).append(',')
                    .append("\"supporters\":")
                    .append(suggestion.getSupporterCount())
                    .append("}");
        }

        return result.append(']').toString();
    }

    private int parseBodyInt(String body, String name) {
        String value = JsonUtil.getString(body, name);

        if (value == null) {
            // a plain JSON number such as "credits":3 (getString only reads "quoted" values)
            int key = body == null ? -1 : body.indexOf("\"" + name + "\"");
            int colon = key < 0 ? -1 : body.indexOf(':', key);
            if (colon >= 0) {
                int start = colon + 1;
                while (start < body.length() && body.charAt(start) == ' ') {
                    start++;
                }
                int end = start;
                while (end < body.length()
                        && (Character.isDigit(body.charAt(end)) || (end == start && body.charAt(end) == '-'))) {
                    end++;
                }
                value = body.substring(start, end);
            }
        }

        try {
            return Integer.parseInt(value == null ? "" : value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid number for " + name);
        }
    }

    private String stringArrayJson(String[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                result.append(',');
            }
            result.append('"')
                    .append(JsonUtil.escape(values[i]))
                    .append('"');
        }
        return result.append(']').toString();
    }

    private String doubleArrayJson(double[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                result.append(',');
            }

            result.append(Double.isFinite(values[i])
                    ? Double.toString(values[i])
                    : "null");
        }
        return result.append(']').toString();
    }

    private String intArrayJson(int[] values) {
        StringBuilder result = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                result.append(',');
            }
            result.append(values[i]);
        }
        return result.append(']').toString();
    }

    private String errorJson(
            String message,
            String exceptionName) {
        return "{"
                + JsonUtil.field("error", message) + ","
                + JsonUtil.field("exception", exceptionName)
                + "}";
    }

    private void send(
            HttpExchange ex,
            int status,
            String json) throws IOException {
        String body = json == null ? "" : json;
        sendBytes(
                ex,
                status,
                "application/json; charset=utf-8",
                body.getBytes(StandardCharsets.UTF_8));
    }

    private String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];

        try (InputStream input = ex.getRequestBody()) {
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
        }

        return new String(
                output.toByteArray(),
                StandardCharsets.UTF_8);
    }

    private void sendBytes(
            HttpExchange ex,
            int status,
            String contentType,
            byte[] body) throws IOException {
        byte[] responseBody = body == null ? new byte[0] : body;

        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, responseBody.length);

        try (OutputStream output = ex.getResponseBody()) {
            output.write(responseBody);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] digits = "0123456789abcdef".toCharArray();
        char[] result = new char[bytes.length * 2];

        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xff;
            result[i * 2] = digits[value >>> 4];
            result[i * 2 + 1] = digits[value & 0x0f];
        }

        return new String(result);
    }

    private static String contentTypeFor(Path file) {
        String name = file.getFileName().toString().toLowerCase();

        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".webp")) return "image/webp";
        if (name.endsWith(".ico")) return "image/x-icon";

        return "application/octet-stream";
    }
}