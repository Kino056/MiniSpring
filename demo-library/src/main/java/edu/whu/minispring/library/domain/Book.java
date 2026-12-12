package edu.whu.minispring.library.domain;

import java.util.Objects;

/**
 * Library book as a domain data object. Created by business code, not by the
 * container. All state decisions and transitions are delegated to {@link BookState}.
 */
public final class Book {

    private final String bookId;
    private BookState state;

    public Book(String bookId) {
        this(bookId, AvailableState.INSTANCE);
    }

    public Book(String bookId, BookState initialState) {
        this.bookId = Objects.requireNonNull(bookId, "bookId must not be null");
        this.state = Objects.requireNonNull(initialState, "initialState must not be null");
    }

    public String bookId() {
        return bookId;
    }

    public String stateName() {
        return state.name();
    }

    public BookState state() {
        return state;
    }

    /** Checks borrowability before any state change or business write. */
    public void ensureBorrowable() {
        state.ensureBorrowable(bookId);
    }

    /** Transitions to the borrowed state; rejects with no side effects when impossible. */
    public void markBorrowed() {
        state = state.onBorrow(bookId);
    }

    public void ensureReturnable() {
        state.ensureReturnable(bookId);
    }

    public void markReturned() {
        state = state.onReturn(bookId);
    }
}
