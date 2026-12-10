package airline.util;

import airline.exceptions.InvalidInputException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Utility class providing sorting operations for lists in the Airline Reservation System.
 */
public final class SortUtils {

    /**
     * Prevents instantiation of this utility class.
     */
    private SortUtils() {
        // Utility class
    }

    /**
     * Sorts the given list in-place according to its elements' natural ordering.
     *
     * @param list the list to sort
     * @param <T>  element type implementing {@link Comparable}
     * @throws InvalidInputException if {@code list} is {@code null}
     */
    public static <T extends Comparable<? super T>> void sort(List<T> list) {
        sort(list, Comparator.naturalOrder());
    }

    /**
     * Sorts the given list in-place using a stable merge sort and the specified comparator.
     *
     * @param list the list to sort
     * @param cmp  the comparator to determine element order
     * @param <T>  element type
     * @throws InvalidInputException if {@code list} or {@code cmp} is {@code null}
     */
    public static <T> void sort(List<T> list, Comparator<? super T> cmp) {
        if (list == null) {
            throw new InvalidInputException("List to sort cannot be null.");
        }
        if (cmp == null) {
            throw new InvalidInputException("Comparator cannot be null.");
        }
        if (list.size() <= 1) {
            return;
        }
        mergeSort(list, 0, list.size() - 1, cmp);
    }

    /**
     * Recursively divides the list range {@code [left, right]} and merges sorted halves.
     *
     * @param list  list being sorted
     * @param left  inclusive start index
     * @param right inclusive end index
     * @param cmp   comparator defining element order
     * @param <T>   element type
     */
    private static <T> void mergeSort(List<T> list, int left, int right, Comparator<? super T> cmp) {
        if (left >= right) {
            return;
        }
        int mid = left + (right - left) / 2;
        mergeSort(list, left, mid, cmp);
        mergeSort(list, mid + 1, right, cmp);
        merge(list, left, mid, right, cmp);
    }

    /**
     * Merges two adjacent sorted sublists {@code [left, mid]} and {@code [mid + 1, right]} back into {@code list}.
     *
     * @param list  target list containing both halves
     * @param left  inclusive start index of the left half
     * @param mid   inclusive end index of the left half
     * @param right inclusive end index of the right half
     * @param cmp   comparator defining element order
     * @param <T>   element type
     */
    private static <T> void merge(List<T> list, int left, int mid, int right, Comparator<? super T> cmp) {
        List<T> leftHalf = new ArrayList<>(list.subList(left, mid + 1));
        List<T> rightHalf = new ArrayList<>(list.subList(mid + 1, right + 1));

        int i = 0;
        int j = 0;
        int k = left;

        while (i < leftHalf.size() && j < rightHalf.size()) {
            // <= 0 preserves stability for equal elements
            if (cmp.compare(leftHalf.get(i), rightHalf.get(j)) <= 0) {
                list.set(k++, leftHalf.get(i++));
            } else {
                list.set(k++, rightHalf.get(j++));
            }
        }

        while (i < leftHalf.size()) {
            list.set(k++, leftHalf.get(i++));
        }

        while (j < rightHalf.size()) {
            list.set(k++, rightHalf.get(j++));
        }
    }
}
