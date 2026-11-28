package umrate.exception;

/**
 * Thrown when: a line in a txt file is malformed.
 * Thrown in: FileHandler.load...()
 * The loader catches it, prints a warning and skips that line, so one bad line never stops start-up.
 */
public class DataFileException extends UMRateException {

    public DataFileException(String file, int lineNumber, String problem) {
        super(file + " line " + lineNumber + ": " + problem);
    }
}
