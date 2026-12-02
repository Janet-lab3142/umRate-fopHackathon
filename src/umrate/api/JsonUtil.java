package umrate.api;

/**
 * Hand-written JSON helpers for the flat request and response objects used by the API.
 * No JSON library or Java Collections are used.
 * Owner: Member C.
 */
public class JsonUtil {

    /** Escapes quotes, backslashes and control characters in a JSON string. */
    public static String escape(String text) {
        if (text == null) {
            return "";
        }

        StringBuilder result = new StringBuilder(text.length() + 16);
        final char[] hex = "0123456789abcdef".toCharArray();

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);

            switch (ch) {
                case '"':
                    result.append("\\\"");
                    break;
                case '\\':
                    result.append("\\\\");
                    break;
                case '\b':
                    result.append("\\b");
                    break;
                case '\f':
                    result.append("\\f");
                    break;
                case '\n':
                    result.append("\\n");
                    break;
                case '\r':
                    result.append("\\r");
                    break;
                case '\t':
                    result.append("\\t");
                    break;
                default:
                    if (ch < 0x20) {
                        result.append("\\u00");
                        result.append(hex[(ch >>> 4) & 0x0f]);
                        result.append(hex[ch & 0x0f]);
                    } else {
                        result.append(ch);
                    }
            }
        }

        return result.toString();
    }

    /** Creates a JSON string field, for example: "name":"value". */
    public static String field(String key, String value) {
        return "\"" + escape(key) + "\":\"" + escape(value) + "\"";
    }

    /** Creates a JSON number field, for example: "score":4.5. */
    public static String field(String key, double value) {
        String jsonValue;
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            jsonValue = "null";
        } else {
            jsonValue = Double.toString(value);
        }

        return "\"" + escape(key) + "\":" + jsonValue;
    }

    /** Creates a JSON integer array field, for example: "scores":[4,5,3,4]. */
    public static String field(String key, int[] values) {
        StringBuilder result = new StringBuilder();
        result.append('"').append(escape(key)).append("\":[");

        if (values != null) {
            for (int i = 0; i < values.length; i++) {
                if (i > 0) {
                    result.append(',');
                }
                result.append(values[i]);
            }
        }

        result.append(']');
        return result.toString();
    }

    /** Creates a standard API error response. */
    public static String error(String message) {
        return "{\"error\":\"" + escape(message) + "\"}";
    }

    /** Reads a string field, returning null when it is missing or is not a JSON string. */
    public static String getString(String json, String key) {
        int valueStart = findValueStart(json, key);
        if (valueStart < 0 || valueStart >= json.length() || json.charAt(valueStart) != '"') {
            return null;
        }

        ParsedString parsed = parseString(json, valueStart);
        return parsed == null ? null : parsed.value;
    }

    /** Reads an integer array field, returning null when missing or malformed. */
    public static int[] getIntArray(String json, String key) {
        int valueStart = findValueStart(json, key);
        if (valueStart < 0 || valueStart >= json.length() || json.charAt(valueStart) != '[') {
            return null;
        }

        int index = valueStart + 1;
        int[] values = new int[4];
        int count = 0;

        while (true) {
            index = skipWhitespace(json, index);
            if (index >= json.length()) {
                return null;
            }

            if (json.charAt(index) == ']') {
                return copyOf(values, count);
            }

            int numberStart = index;
            if (json.charAt(index) == '-') {
                index++;
            }

            int digitStart = index;
            while (index < json.length()
                    && json.charAt(index) >= '0'
                    && json.charAt(index) <= '9') {
                index++;
            }

            if (digitStart == index) {
                return null;
            }

            final int number;
            try {
                number = Integer.parseInt(json.substring(numberStart, index));
            } catch (NumberFormatException e) {
                return null;
            }

            if (count == values.length) {
                int[] larger = new int[values.length * 2];
                System.arraycopy(values, 0, larger, 0, values.length);
                values = larger;
            }
            values[count] = number;
            count++;

            index = skipWhitespace(json, index);
            if (index >= json.length()) {
                return null;
            }

            char delimiter = json.charAt(index);
            if (delimiter == ']') {
                return copyOf(values, count);
            }
            if (delimiter != ',') {
                return null;
            }

            index++;
            int next = skipWhitespace(json, index);
            if (next >= json.length() || json.charAt(next) == ']') {
                return null;
            }
            index = next;
        }
    }

    /** Finds the start of a field's value in a JSON object. */
    private static int findValueStart(String json, String key) {
        if (json == null || key == null) {
            return -1;
        }

        int index = 0;
        while (index < json.length()) {
            if (json.charAt(index) != '"') {
                index++;
                continue;
            }

            ParsedString parsedKey = parseString(json, index);
            if (parsedKey == null) {
                return -1;
            }

            int afterKey = skipWhitespace(json, parsedKey.nextIndex);
            if (afterKey < json.length()
                    && json.charAt(afterKey) == ':'
                    && key.equals(parsedKey.value)) {
                return skipWhitespace(json, afterKey + 1);
            }

            index = parsedKey.nextIndex;
        }

        return -1;
    }

    /** Parses one JSON string and returns its decoded value and next character index. */
    private static ParsedString parseString(String json, int quoteIndex) {
        if (json == null || quoteIndex < 0 || quoteIndex >= json.length()
                || json.charAt(quoteIndex) != '"') {
            return null;
        }

        StringBuilder value = new StringBuilder();
        int index = quoteIndex + 1;

        while (index < json.length()) {
            char ch = json.charAt(index);

            if (ch == '"') {
                return new ParsedString(value.toString(), index + 1);
            }

            if (ch < 0x20) {
                return null;
            }

            if (ch != '\\') {
                value.append(ch);
                index++;
                continue;
            }

            index++;
            if (index >= json.length()) {
                return null;
            }

            char escaped = json.charAt(index);
            switch (escaped) {
                case '"':
                    value.append('"');
                    index++;
                    break;
                case '\\':
                    value.append('\\');
                    index++;
                    break;
                case '/':
                    value.append('/');
                    index++;
                    break;
                case 'b':
                    value.append('\b');
                    index++;
                    break;
                case 'f':
                    value.append('\f');
                    index++;
                    break;
                case 'n':
                    value.append('\n');
                    index++;
                    break;
                case 'r':
                    value.append('\r');
                    index++;
                    break;
                case 't':
                    value.append('\t');
                    index++;
                    break;
                case 'u':
                    if (index + 4 >= json.length()) {
                        return null;
                    }

                    int codePoint = 0;
                    for (int i = 1; i <= 4; i++) {
                        int digit = Character.digit(json.charAt(index + i), 16);
                        if (digit < 0) {
                            return null;
                        }
                        codePoint = (codePoint << 4) | digit;
                    }

                    value.append((char) codePoint);
                    index += 5;
                    break;
                default:
                    return null;
            }
        }

        return null;
    }

    /** Advances past JSON whitespace characters. */
    private static int skipWhitespace(String text, int index) {
        while (index < text.length()) {
            char ch = text.charAt(index);
            if (ch != ' ' && ch != '\n' && ch != '\r' && ch != '\t') {
                break;
            }
            index++;
        }
        return index;
    }

    /** Copies the populated values into an exact-length array. */
    private static int[] copyOf(int[] source, int length) {
        int[] result = new int[length];
        System.arraycopy(source, 0, result, 0, length);
        return result;
    }

    /** Stores a parsed string and the position immediately after its closing quote. */
    private static final class ParsedString {
        private final String value;
        private final int nextIndex;

        private ParsedString(String value, int nextIndex) {
            this.value = value;
            this.nextIndex = nextIndex;
        }
    }
}