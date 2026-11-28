package umrate.exception;

/**
 * Thrown when: AI moderation (or the offline bad-word check) answers BLOCK (R8).
 * Thrown in: AIService.moderate()
 * The reason from the AI is shown to the student so they know what to fix.
 */
public class InappropriateCommentException extends UMRateException {

    public InappropriateCommentException(String reason) {
        super("Inappropriate content, please edit: " + reason);
    }
}
