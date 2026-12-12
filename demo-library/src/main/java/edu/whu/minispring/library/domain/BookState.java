package edu.whu.minispring.library.domain;

/**
 * State pattern: a book delegates borrow/return decisions and transitions to its
 * current state object instead of keeping a central switch on a status field.
 */
public interface BookState {

    String name();

    void ensureBorrowable(String bookId);

    void ensureReturnable(String bookId);

    /** State after a successful borrow; rejected states throw. */
    BookState onBorrow(String bookId);

    /** State after a successful return; rejected states throw. */
    BookState onReturn(String bookId);
}
