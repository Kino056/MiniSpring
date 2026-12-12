package edu.whu.minispring.library.domain;

/**
 * Raised when an operation is not allowed in the book's current state.
 * A rejected operation must leave the book state, records and events unchanged.
 */
public final class BookStateException extends RuntimeException {

    public BookStateException(String message) {
        super(message);
    }
}
