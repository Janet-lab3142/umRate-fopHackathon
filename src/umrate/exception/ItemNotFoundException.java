package umrate.exception;

/**
 * Thrown when: The item id does not exist, e.g. deleted by Admin (R9).
 * Thrown in: ItemManager.findById()
 */
public class ItemNotFoundException extends UMRateException {

    public ItemNotFoundException() {
        super("Item not found");
    }

    public ItemNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}
