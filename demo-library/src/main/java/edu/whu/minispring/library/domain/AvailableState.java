package edu.whu.minispring.library.domain;

/** AVAILABLE: borrow is allowed, return is rejected. */
public final class AvailableState implements BookState {

    public static final AvailableState INSTANCE = new AvailableState();

    private AvailableState() {
    }

    @Override
    public String name() {
        return "AVAILABLE";
    }

    @Override
    public void ensureBorrowable(String bookId) {
        // A available book is always borrowable.
    }

    @Override
    public void ensureReturnable(String bookId) {
        throw new BookStateException("Cannot return book '" + bookId + "': it is AVAILABLE, not BORROWED");
    }

    @Override
    public BookState onBorrow(String bookId) {
        return BorrowedState.INSTANCE;
    }

    @Override
    public BookState onReturn(String bookId) {
        ensureReturnable(bookId);
        return this;
    }
}
