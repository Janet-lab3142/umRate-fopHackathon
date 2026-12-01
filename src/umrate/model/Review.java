package umrate.model;

import umrate.exception.InvalidRatingException;

/**
 * One review: 4 scores + a comment.
 * Line in reviews.txt (comment is always the LAST field, because it may contain anything):
 * id|itemId|matricNo|semester|s1|s2|s3|s4|status|date|photoFile|comment
 * R0042|F003|U2102345|2026/2027-S1|4|5|3|4|VISIBLE|2026-11-20||Cheap and tasty, a bit crowded at noon
 * Owner: Member A.
 */
public class Review {

    public static final String VISIBLE = "VISIBLE";
    public static final String FLAGGED = "FLAGGED";   // waiting for Admin (R8)

    private String id;          // R0042
    private String itemId;      // F003
    private String matricNo;    // stored even for parties, to stop duplicates (R6)
    private String semester;    // 2026/2027-S1
    private int[] scores;       // 4 scores, same order as RateableItem.getCriteria()
    private String status;      // VISIBLE or FLAGGED
    private String date;        // 2026-11-20
    private String photoFile;   // "" when there is no photo (R14 only)
    private String comment;

    /** R3: throws if any score is not a whole number 1-5, or there are not exactly 4. */
    public Review(String id, String itemId, String matricNo, String semester, int[] scores,
                  String status, String date, String photoFile, String comment) throws InvalidRatingException {
        // Validate the score array before assigning any fields.
        if (scores == null || scores.length != 4) {
            throw new InvalidRatingException();
        }
        for (int score : scores) {
            if (score < 1 || score > 5) {
                throw new InvalidRatingException();
            }
        }

        // Store a copy so callers cannot change this review's scores through their array.
        this.scores = new int[4];
        for (int i = 0; i < 4; i++) {
            this.scores[i] = scores[i];
        }

        this.id = id;
        this.itemId = itemId;
        this.matricNo = matricNo;
        this.semester = semester;
        this.status = status;
        this.date = date;
        this.photoFile = photoFile == null ? "" : photoFile;
        this.comment = comment == null ? "" : comment;
    }

    public String getId() {
        return id;
    }

    public String getItemId() {
        return itemId;
    }

    public String getMatricNo() {
        return matricNo;
    }

    public String getSemester() {
        return semester;
    }

    public int[] getScores() {
        return scores;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDate() {
        return date;
    }

    public String getPhotoFile() {
        return photoFile;
    }

    public String getComment() {
        return comment;
    }

    /** Used when a student edits their review. Same R3 check as the constructor. */
    public void update(int[] newScores, String newComment) throws InvalidRatingException {
        // Validate all scores before changing the existing review.
        if (newScores == null || newScores.length != 4) {
            throw new InvalidRatingException();
        }
        for (int score : newScores) {
            if (score < 1 || score > 5) {
                throw new InvalidRatingException();
            }
        }

        // Store a copy of the new scores and replace the comment.
        this.scores = new int[4];
        for (int i = 0; i < 4; i++) {
            this.scores[i] = newScores[i];
        }
        this.comment = newComment == null ? "" : newComment;
    }

    /** | and line breaks in the comment become / and a space before saving (spec section 8). */
    public String toFileLine() {
        // Keep the comment as the last field and prevent it from creating extra records.
        return safeField(id) + "|"
                + safeField(itemId) + "|"
                + safeField(matricNo) + "|"
                + safeField(semester) + "|"
                + scores[0] + "|"
                + scores[1] + "|"
                + scores[2] + "|"
                + scores[3] + "|"
                + safeField(status) + "|"
                + safeField(date) + "|"
                + safeField(photoFile) + "|"
                + safeField(comment);
    }

    private static String safeField(String value) {
        // Replace file separators and line breaks so one review stays on one line.
        if (value == null) {
            return "";
        }
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }
}
