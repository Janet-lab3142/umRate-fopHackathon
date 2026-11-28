package umrate.ai;

import umrate.exception.InappropriateCommentException;
import umrate.model.RateableItem;
import umrate.model.Review;

/**
 * The two AI features (spec section 10), using java.net.http.HttpClient.
 * The demo must never freeze: if the API fails or there is no key, use the fallbacks below.
 * Keep the API key in an environment variable (or apikey.txt OUTSIDE data/). Never put it in the zip.
 * Owner: Member C.
 */
public class AIService {

    /** Offline fallback for moderation. Add more words; keep them lower case. */
    private static final String[] BANNED_WORDS = {
        "stupid", "idiot", "bodoh", "sampah", "babi"
    };

    private String apiKey;   // null or empty = offline mode

    public AIService(String apiKey) {
        this.apiKey = apiKey;
    }

    public boolean isOnline() {
        return apiKey != null && !apiKey.isEmpty();
    }

    /**
     * B. Moderation, called for every new or edited review.
     * The AI answers one line: OK, FLAG: reason, or BLOCK: reason.
     *   BLOCK -> throw InappropriateCommentException(reason)
     *   FLAG  -> return "FLAG: reason" (ReviewManager saves it as FLAGGED)
     *   OK    -> return "OK"
     * Parties ("PARTY") use a stricter prompt: criticising performance is fine, attacking people is not.
     * Offline: BLOCK if the comment contains a banned word, otherwise OK.
     */
    public String moderate(String comment, String category) throws InappropriateCommentException {
        // TODO Member C
        throw new UnsupportedOperationException("TODO moderate");
    }

    /**
     * A. Summary for the detail page, only when the item has 3 or more VISIBLE reviews.
     * Send the category, the 4 averages and the latest 30 comments; ask for exactly
     * PROS: ... / CONS: ... / VERDICT: ... so Java can split the answer.
     * Returns {pros, cons, verdict}, or null when the AI is unavailable (the page shows "AI summary unavailable").
     * FileHandler.loadSummary / saveSummary cache it, so the AI is only called when the review count changes.
     */
    public String[] summarise(RateableItem item, double[] averages, Review[] reviews) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO summarise");
    }

    /** Sends one prompt to the AI API and returns its text answer. Throws on network errors. */
    private String callApi(String prompt) throws Exception {
        // TODO Member C: build the JSON request with JsonUtil, send it with HttpClient, read the answer text
        throw new UnsupportedOperationException("TODO callApi");
    }
}
