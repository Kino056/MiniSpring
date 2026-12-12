package edu.whu.minispring.library.domain;

/** MAINTENANCE: both borrow and return are rejected. */
public final class MaintenanceState implements BookState {

    public static final MaintenanceState INSTANCE = new MaintenanceState();

    private MaintenanceState() {
    }

    @Override
    public String name() {
        return "MAINTENANCE";
    }

    @Override
    public void ensureBorrowable(String bookId) {
        throw new BookStateException("Cannot borrow book '" + bookId + "': it is under MAINTENANCE");
    }

    @Override
    public void ensureReturnable(String bookId) {
        throw new BookStateException("Cannot return book '" + bookId + "': it is under MAINTENANCE");
    }

    @Override
    public BookState onBorrow(String bookId) {
        ensureBorrowable(bookId);
        return this;
    }

    @Override
    public BookState onReturn(String bookId) {
        ensureReturnable(bookId);
        return this;
    }
}
