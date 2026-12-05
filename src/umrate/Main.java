package umrate;

import umrate.ai.AIService;
import umrate.api.ApiServer;
import umrate.manager.ItemManager;
import umrate.manager.ReviewManager;
import umrate.manager.SuggestionManager;
import umrate.manager.UserManager;
import umrate.storage.FileHandler;

/**
 * Start-up: load every txt file into the arrays, then start the web server.
 * Run from the um-rate/ folder so data/ and web/ are found.
 */
public class Main {

    public static void main(String[] args) throws Exception {
        FileHandler files = new FileHandler();
        UserManager users = new UserManager();
        ItemManager items = new ItemManager();
        ReviewManager reviews = new ReviewManager();
        SuggestionManager suggestions = new SuggestionManager();

        files.loadUsers(users);
        files.loadItems(items);
        files.loadDetails(items);
        files.loadReviews(reviews);
        files.loadVotes(reviews);
        files.loadReports(reviews);
        files.loadSuggestions(suggestions);
        String semester = files.loadConfig("currentSemester", "2026/2027-S1");

        AIService ai = new AIService(System.getenv("ILMU_API_KEY"));   // null = apikey.txt, else offline fallback

        ApiServer server = new ApiServer(users, items, reviews, suggestions, ai, files, semester);
        server.start();
        System.out.println("UM-Rate running at http://localhost:" + ApiServer.PORT
                + " (" + users.getUserCount() + " users, " + items.getItemCount() + " items, "
                + reviews.getReviewCount() + " reviews, AI " + (ai.isOnline() ? "online" : "offline") + ")");
    }
}