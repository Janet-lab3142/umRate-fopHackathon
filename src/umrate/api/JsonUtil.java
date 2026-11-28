package umrate.api;

/**
 * Hand-written JSON helpers (spec section 9): build with StringBuilder, read simple fields by hand.
 * No Gson: it uses Collections inside.
 * Only needs to handle the flat objects our API uses, e.g. {"itemId":"F003","scores":[4,5,3,4],"comment":"..."}
 * Owner: Member C.
 */
public class JsonUtil {

    /** Escapes " \ and control characters so a comment cannot break the JSON. */
    public static String escape(String text) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO escape");
    }

    /** "key":"value" with the value escaped. */
    public static String field(String key, String value) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO field(String)");
    }

    /** "key":12.5 (numbers are not quoted). */
    public static String field(String key, double value) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO field(double)");
    }

    /** "key":[1,2,3] */
    public static String field(String key, int[] values) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO field(int[])");
    }

    /** {"error":"message"} */
    public static String error(String message) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO error");
    }

    /** Reads a string field from a request body, or null when the key is missing. */
    public static String getString(String json, String key) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO getString");
    }

    /** Reads an int array field, e.g. "scores":[4,5,3,4], or null when missing. */
    public static int[] getIntArray(String json, String key) {
        // TODO Member C
        throw new UnsupportedOperationException("TODO getIntArray");
    }
}
