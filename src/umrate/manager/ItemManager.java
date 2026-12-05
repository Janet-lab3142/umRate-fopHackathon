package umrate.manager;

import umrate.exception.InvalidInputException;

import umrate.exception.ItemNotFoundException;
import umrate.exception.StorageFullException;
import umrate.exception.UnauthorizedActionException;
import umrate.model.RateableItem;
import umrate.model.Course;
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

    /**
     * Used by FileHandler when loading items.txt (no permission check).
     */
    public void addLoaded(RateableItem item) throws StorageFullException {

        if (itemCount >= MAX_ITEMS) {
            throw new StorageFullException("Item storage is full");
        }

        items[itemCount] = item;
        itemCount++;
    }

    /**
     * R10: only an Admin may add an item.
     */
    public void addItem(RateableItem item, User actor)
            throws UnauthorizedActionException, StorageFullException, InvalidInputException {
        if (actor == null || !actor.canManage()) {
            throw new UnauthorizedActionException("Only an Admin can add items.");
        }
        if (item == null) {
            throw new IllegalArgumentException("Item is required");
        }
        if (item.getName() == null || item.getName().trim().isEmpty()) {
            throw new InvalidInputException("Give the new listing a name");
        }
        if (item instanceof Course
                && (((Course) item).getCode() == null || !((Course) item).getCode().matches("[A-Za-z]{3,4}\\d{4}"))) {
            throw new InvalidInputException("Start a course with its code, for example WIA2005 Algorithm Design");
        }
        if (itemCount >= MAX_ITEMS) {
            throw new StorageFullException("Item storage is full.");
        }

        // Prevent two catalogue items from using the same ID.
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getId().equals(item.getId())) {
                throw new IllegalArgumentException("An item with this ID already exists");
            }
        }

        // Add the item only after all checks pass.
        items[itemCount] = item;
        itemCount++;
    }

    /**
     * R10: only an Admin may delete.
     */
    public void deleteItem(String id, User actor)
            throws UnauthorizedActionException, ItemNotFoundException {
        if (actor == null || !actor.canManage()) {
            throw new UnauthorizedActionException("Only an Admin can delete items.");
        }
        int index = -1;

        for (int i = 0; i < itemCount; i++) {
            if (items[i].getId().equals(id)) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            throw new ItemNotFoundException("Item not found: " + id);
        }
        /**Shift the later items left so there is no gap in the array.*/

        for (int i = index; i < itemCount - 1; i++) {
            items[i] = items[i + 1];
        }

        // Remove the duplicate reference at the last position.
        items[itemCount - 1] = null;
        itemCount--;
    }


    /**
     * R9: Find item using its ID.
     */
    public RateableItem findById(String id)
            throws ItemNotFoundException {
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getId().equals(id)) {
                return items[i];

            }
        }
        throw new ItemNotFoundException("Item not found: " + id);
    }

    //return all items belonging to one category
    /**
     * All items of one category (COURSE, CAFE, STUDYSPOT, PARTY).
     * Return a new array of EXACTLY the right length: count first, then copy.
     */
    public RateableItem[] listByCategory(String category) {
        int count = 0;

        //1, count matching items
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getCategory().equalsIgnoreCase(category)) {
                count++;
            }
        }

        //create array with the exact size
        RateableItem[] result = new RateableItem[count];

        //2, copy matching items
        int index = 0;

        for (int i = 0; i < itemCount; i++) {
            if (items[i].getCategory().equalsIgnoreCase(category)) {
                result[index] = items[i];
                index++;
            }
        }
        return result;
    }


    //search items names and course codes
    //case-insensitive and return an exact length array
    /** Items whose name (or course code) contains the query, ignoring case. Same exact-length rule. */
    public RateableItem[] search(String query) {
        String keyword = query == null ? "" : query.trim().toLowerCase();
        if (keyword.isEmpty()) {
            return new RateableItem[0];
        }

        // count matching items
        int count = 0;
        for (int i = 0; i < itemCount; i++) {
            if (matches(items[i], keyword)) {
                count++;
            }
        }

        // copy matching items
        RateableItem[] result = new RateableItem[count];
        int index = 0;
        for (int i = 0; i < itemCount; i++) {
            if (matches(items[i], keyword)) {
                result[index] = items[i];
                index++;
            }
        }
        return result;
    }

    /** Name, course code ("WIX1002 Fundamentals ..."), or any fact such as the location or opening hours. */
    private static boolean matches(RateableItem item, String keyword) {
        String text = item.getName();
        if (item instanceof Course) {
            text = ((Course) item).getCode() + " " + text;
        }
        for (int i = 0; i < item.getFactCount(); i++) {
            text += " " + item.getFactValues()[i];
        }
        return text.toLowerCase().contains(keyword);
    }

    //sorting highest average rating first using bubble sort
    /** Sort highest average first, in place. Write the sort yourself (e.g. bubble sort), no Arrays.sort with a list. */
    public void sortByRating(RateableItem[] list, ReviewManager reviews) {
        for (int i = 0; i < list.length - 1; i++) {

            for (int j = 0; j < list.length - 1 - i; j++) {

                double currentAverage =
                        reviews.overallAverage(list[j]);

                double nextAverage =
                        reviews.overallAverage(list[j + 1]);

                // Swap if the next item has a higher rating.
                if (nextAverage > currentAverage) {

                    RateableItem temp = list[j];
                    list[j] = list[j + 1];
                    list[j + 1] = temp;
                }
            }
        }
    }

    //generate nex available ID for a category
    /** Next free id for a category, e.g. F005. Prefixes: C, F, S, P. */
    public String nextId(String category) {
        String prefix;

        switch (category.toUpperCase()) {
            case "COURSE":
                prefix = "C";
                break;

            case "CAFE":
                prefix = "F";
                break;

            case "STUDYSPOT":
                prefix = "S";
                break;

            case "PARTY":
                prefix = "P";
                break;

            default:
                throw new IllegalArgumentException(
                        "Unknown category: " + category);
        }

        int maxNumber = 0;

        //find largest number with this prefix
        for (int i = 0; i < itemCount; i++) {

            String existingId = items[i].getId();

            if (existingId.startsWith(prefix)) {

                try {
                    int number = Integer.parseInt(
                            existingId.substring(1));

                    if (number > maxNumber) {
                        maxNumber = number;
                    }

                }
                catch (NumberFormatException e) {
                }
            }
        }

        int nextNumber = maxNumber + 1;

        // Format the number using three digits.
        if (nextNumber < 10) {
            return prefix + "00" + nextNumber;
        } else if (nextNumber < 100) {
            return prefix + "0" + nextNumber;
        } else {
            return prefix + nextNumber;
        }
    }

    public RateableItem[] getItems() {
        return items;
    }

    public int getItemCount() {
        return itemCount;
    }
}
