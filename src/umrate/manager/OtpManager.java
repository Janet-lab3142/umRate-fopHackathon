package umrate.manager;

import java.security.SecureRandom;

import umrate.exception.InvalidOtpException;
import umrate.exception.StorageFullException;

/**
 * Sign-up codes: a 6-digit one-time code is emailed to the student's Siswamail, and the account
 * is only created when the student types it back. Proves the student owns that mailbox.
 * Kept in memory only (plain arrays + counter, no collections): a code is useless after a restart anyway.
 * Rules: valid for 10 minutes, 5 tries, a new code at most once a minute.
 */
public class OtpManager {

    public static final int MAX_PENDING = 200;
    public static final long VALID_MS = 10 * 60 * 1000L;
    public static final long RESEND_MS = 60 * 1000L;
    public static final int MAX_TRIES = 5;

    private final String[] emails = new String[MAX_PENDING];
    private final String[] codes = new String[MAX_PENDING];
    private final long[] issuedAt = new long[MAX_PENDING];
    private final int[] tries = new int[MAX_PENDING];
    private int pendingCount = 0;

    private final SecureRandom random = new SecureRandom();

    /** Makes a new code for this email (replacing an older one) and returns it so it can be emailed. */
    public String issue(String email) throws InvalidOtpException, StorageFullException {
        String key = email.trim().toLowerCase();
        long now = System.currentTimeMillis();
        removeExpired(now);

        int index = indexOf(key);
        if (index >= 0 && now - issuedAt[index] < RESEND_MS) {
            long wait = (RESEND_MS - (now - issuedAt[index]) + 999) / 1000;
            throw new InvalidOtpException("Wait " + wait + " seconds before asking for a new code");
        }
        if (index < 0) {
            if (pendingCount >= MAX_PENDING) {
                throw new StorageFullException("Too many sign-ups in progress. Try again in a few minutes");
            }
            index = pendingCount;
            pendingCount++;
            emails[index] = key;
        }

        String code = String.valueOf(100000 + random.nextInt(900000));   // always 6 digits
        codes[index] = code;
        issuedAt[index] = now;
        tries[index] = 0;
        return code;
    }

    /** Checks the code without using it up, so a sign-up that fails for another reason can be retried. */
    public void verify(String email, String code) throws InvalidOtpException {
        if (code == null || !code.trim().matches("\\d{6}")) {
            throw new InvalidOtpException("Enter the 6-digit code sent to your Siswamail");
        }
        String key = email == null ? "" : email.trim().toLowerCase();
        long now = System.currentTimeMillis();
        int index = indexOf(key);

        if (index < 0) {
            throw new InvalidOtpException("Ask for a code first: press Send code");
        }
        if (now - issuedAt[index] > VALID_MS) {
            removeAt(index);
            throw new InvalidOtpException("The code has expired. Press Send code to get a new one");
        }
        if (tries[index] >= MAX_TRIES) {
            removeAt(index);
            throw new InvalidOtpException("Too many wrong codes. Press Send code to get a new one");
        }
        if (!codes[index].equals(code.trim())) {
            tries[index]++;
            int left = MAX_TRIES - tries[index];
            throw new InvalidOtpException("The code is wrong. " + left + (left == 1 ? " try" : " tries") + " left");
        }
    }

    /** Called after the account was created: the code cannot be used again. */
    public void consume(String email) {
        int index = indexOf(email == null ? "" : email.trim().toLowerCase());
        if (index >= 0) {
            removeAt(index);
        }
    }

    private int indexOf(String key) {
        for (int i = 0; i < pendingCount; i++) {
            if (emails[i].equals(key)) {
                return i;
            }
        }
        return -1;
    }

    private void removeExpired(long now) {
        for (int i = pendingCount - 1; i >= 0; i--) {
            if (now - issuedAt[i] > VALID_MS) {
                removeAt(i);
            }
        }
    }

    /** Moves the last entry into the gap, so the arrays stay packed. */
    private void removeAt(int index) {
        int last = pendingCount - 1;
        emails[index] = emails[last];
        codes[index] = codes[last];
        issuedAt[index] = issuedAt[last];
        tries[index] = tries[last];
        emails[last] = null;
        codes[last] = null;
        pendingCount--;
    }
}
