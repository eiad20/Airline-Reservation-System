package airline.flights;

/**
 * Contract for domain entities that can be matched against a user search keyword.
 */
public interface Searchable {
    /**
     * Checks whether this entity matches the given search keyword.
     *
     * @param keyword search term to match against (implementations typically ignore case)
     * @return {@code true} if this entity matches the keyword, {@code false} otherwise
     */
    boolean matches(String keyword);
}
