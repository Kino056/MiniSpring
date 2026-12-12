package edu.whu.minispring.library.domain;

/** BORROWED: return is allowed, a second borrow is rejected. */
public final class BorrowedState implements BookState {

    public static final BorrowedState INSTANCE = new BorrowedState();

    private BorrowedState() {
    }

    @Override
    public String name() {
        return "BORROWED";
    }

    @Override
    public void ensureBorrowable(String bookId) {
        throw new BookStateException("Cannot borrow book '" + bookId + "': it is already BORROWED");
    }

    @Override
    public void ensureReturnable(String bookId) {
        // A borrowed book is always returnable.
    }

    @Override
    public BookState onBorrow(String bookId) {
        ensureBorrowable(bookId);
        return this;
    }

    @Override
    public BookState onReturn(String bookId) {
        return AvailableState.INSTANCE;
    }
}
