package airline.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import airline.exceptions.InvalidInputException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;

class SortUtilsTest {

    private record Item(int key, String tag) {}

    @Test
    void sortNaturalOrderSortsIntegersInPlace() {
        List<Integer> numbers = new ArrayList<>(Arrays.asList(5, 1, 4, 2, 8, 5, 3));

        SortUtils.sort(numbers);

        assertEquals(Arrays.asList(1, 2, 3, 4, 5, 5, 8), numbers);
    }

    @Test
    void sortHandlesEmptyAndSingleElementLists() {
        List<String> empty = new ArrayList<>();
        List<String> single = new ArrayList<>(List.of("MS101"));

        SortUtils.sort(empty);
        SortUtils.sort(single);

        assertEquals(Collections.emptyList(), empty);
        assertEquals(List.of("MS101"), single);
    }

    @Test
    void sortWithComparatorPreservesRelativeOrderForEqualKeys() {
        Item firstTwo = new Item(2, "first");
        Item one = new Item(1, "only");
        Item secondTwo = new Item(2, "second");
        List<Item> items = new ArrayList<>(Arrays.asList(firstTwo, one, secondTwo));

        SortUtils.sort(items, Comparator.comparingInt(Item::key));

        assertSame(one, items.get(0));
        assertSame(firstTwo, items.get(1));
        assertSame(secondTwo, items.get(2));
    }

    @Test
    void sortThrowsInvalidInputExceptionForNullArguments() {
        assertThrows(InvalidInputException.class, () -> SortUtils.sort((List<Integer>) null));
        assertThrows(InvalidInputException.class, () -> SortUtils.sort(new ArrayList<>(List.of(1, 2)), null));
    }
}
