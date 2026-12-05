package umrate.mail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Sends the sign-up code by email over SMTP with SSL (port 465), written with plain sockets
 * so no extra library is needed.
 *
 * Sender account: UMRATE_SMTP_USER and UMRATE_SMTP_PASS environment variables, or smtp.txt
 * OUTSIDE data/ with two lines: the sender email, then its app password. smtp.txt is never committed.
 * For a Gmail sender: turn on 2-Step Verification, then create an App password and use that.
 * Optional third line in smtp.txt (or UMRATE_SMTP_HOST): the SMTP host, smtp.gmail.com by default.
 *
 * With no sender account the code is printed in the server console instead (demo mode).
 */
public class Mailer {

    private static final int PORT = 465;
    private static final int TIMEOUT_MS = 15000;

    private final String user;
    private final String password;
    private final String host;

    public Mailer() {
        String u = System.getenv("UMRATE_SMTP_USER");
        String p = System.getenv("UMRATE_SMTP_PASS");
        String h = System.getenv("UMRATE_SMTP_HOST");

        if (isBlank(u) || isBlank(p)) {
            String[] lines = readSmtpFile();
            if (lines != null && lines.length >= 2) {
                u = lines[0].trim();
                p = lines[1].trim().replace(" ", "");   // Gmail shows app passwords in groups of 4
                if (lines.length >= 3 && !isBlank(lines[2])) {
                    h = lines[2].trim();
                }
            }
        }
        user = isBlank(u) ? null : u.trim();
        password = isBlank(p) ? null : p.trim();
        host = isBlank(h) ? "smtp.gmail.com" : h.trim();
    }

    public boolean isConfigured() {
        return user != null && password != null;
    }

    /**
     * Emails the code. Returns true if it was emailed, false if the code was only printed
     * in the console (no sender account set up, or the email could not be sent).
     */
    public boolean sendCode(String to, String code) {
        String subject = "Your UM-Rate sign-up code: " + code;
        String body = "Hi,\r\n\r\n"
                + "Your UM-Rate sign-up code is " + code + ".\r\n"
                + "It is valid for 10 minutes. If you did not try to sign up, you can ignore this email.\r\n\r\n"
                + "UM-Rate, rated by UM students\r\n";

        if (!isConfigured()) {
            System.out.println("[sign-up code, demo mode] " + to + " -> " + code);
            return false;
        }
        try {
            send(to, subject, body);
            System.out.println("[sign-up code] emailed to " + to);
            return true;
        } catch (IOException e) {
            System.out.println("[sign-up code] email failed (" + e.getMessage() + "), code for " + to + " -> " + code);
            return false;
        }
    }

    private void send(String to, String subject, String body) throws IOException {
        SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket(host, PORT);
        try {
            socket.setSoTimeout(TIMEOUT_MS);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            Writer out = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);

            expect(in, "220");
            command(out, in, "EHLO umrate.local", "250");
            command(out, in, "AUTH LOGIN", "334");
            command(out, in, base64(user), "334");
            command(out, in, base64(password), "235");
            command(out, in, "MAIL FROM:<" + user + ">", "250");
            command(out, in, "RCPT TO:<" + to + ">", "250");
            command(out, in, "DATA", "354");

            String message = "From: UM-Rate <" + user + ">\r\n"
                    + "To: <" + to + ">\r\n"
                    + "Subject: " + subject + "\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "\r\n"
                    + body
                    + "\r\n.\r\n";
            out.write(message);
            out.flush();
            expect(in, "250");
            command(out, in, "QUIT", "221");
        } finally {
            socket.close();
        }
    }

    private static void command(Writer out, BufferedReader in, String line, String wanted) throws IOException {
        out.write(line + "\r\n");
        out.flush();
        expect(in, wanted);
    }

    /** Reads one SMTP reply (it can span several "250-..." lines) and checks its 3-digit code. */
    private static void expect(BufferedReader in, String wanted) throws IOException {
        String line;
        do {
            line = in.readLine();
            if (line == null) {
                throw new IOException("the mail server closed the connection");
            }
        } while (line.length() > 3 && line.charAt(3) == '-');

        if (!line.startsWith(wanted)) {
            throw new IOException("mail server said: " + line);
        }
    }

    private static String base64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** smtp.txt in the run folder, then ~/Documents/smtp.txt (same places as apikey.txt). */
    private static String[] readSmtpFile() {
        Path[] places = {
                Path.of("smtp.txt"),
                Path.of(System.getProperty("user.home"), "Documents", "smtp.txt")
        };
        for (int i = 0; i < places.length; i++) {
            try {
                if (Files.exists(places[i])) {
                    String text = Files.readString(places[i]).trim();
                    if (!text.isEmpty()) {
                        return text.split("\\r?\\n");
                    }
                }
            } catch (IOException e) {
                // try the next place
            }
        }
        return null;
    }
}
