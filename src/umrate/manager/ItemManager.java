package umrate.manager;

import umrate.exception.ItemNotFoundException;
import umrate.exception.StorageFullException;
import umrate.exception.UnauthorizedActionException;
import umrate.model.RateableItem;
import umrate.model.User;

/**
 * Keeps every course, cafe, study spot and party in ONE RateableItem[] array.
 * Because the array type is the parent class, one loop can handle all 4 categories (polymorphism).
 * Owner: Member B.
 */
public class ItemManager {

    public static final int MAX_ITEMS = 300;

    private RateableItem[] items = new RateableItem[MAX_ITEMS];
    private int itemCount = 0;

    /** Used by FileHandler when loading items.txt (no permission check). */
    public void addLoaded(RateableItem item) throws StorageFullException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO addLoaded");
    }

    /** R10: only an Admin may add. */
    public void addItem(RateableItem item, User actor) throws UnauthorizedActionException, StorageFullException {
        // TODO Member B: check actor.canManage(), then add
        throw new UnsupportedOperationException("TODO addItem");
    }

    /** R10: only an Admin may delete. Shift the later items left so there is no gap in the array. */
    public void deleteItem(String id, User actor) throws UnauthorizedActionException, ItemNotFoundException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO deleteItem");
    }

    /** R9 */
    public RateableItem findById(String id) throws ItemNotFoundException {
        // TODO Member B
        throw new UnsupportedOperationException("TODO findById");
    }

    /**
     * All items of one category (COURSE, CAFE, STUDYSPOT, PARTY).
     * Return a new array of EXACTLY the right length: count first, then copy.
     */
    public RateableItem[] listByCategory(String category) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO listByCategory");
    }

    /** Items whose name (or course code) contains the query, ignoring case. Same exact-length rule. */
    public RateableItem[] search(String query) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO search");
    }

    /** Sort highest average first, in place. Write the sort yourself (e.g. bubble sort), no Arrays.sort with a list. */
    public void sortByRating(RateableItem[] list, ReviewManager reviews) {
        // TODO Member B: use reviews.overallAverage(item) to compare
        throw new UnsupportedOperationException("TODO sortByRating");
    }

    /** Next free id for a category, e.g. F005. Prefixes: C, F, S, P. */
    public String nextId(String category) {
        // TODO Member B
        throw new UnsupportedOperationException("TODO nextId");
    }

    public RateableItem[] getItems() {
        return items;
    }

    public int getItemCount() {
        return itemCount;
    }
}
