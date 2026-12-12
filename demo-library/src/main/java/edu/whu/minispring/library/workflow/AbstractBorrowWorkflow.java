package edu.whu.minispring.library.workflow;

import edu.whu.minispring.library.domain.Book;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;

import java.util.Objects;

/**
 * Template Method pattern. The borrow skeleton is fixed and final:
 * find book -> check borrowable -> route policy -> mark borrowed -> save record
 * -> publish success -> return record. Subclasses only supply publishSuccess.
 *
 * <p>Return is also fixed: a non-borrowed book is rejected and no event fires.
 */
public abstract class AbstractBorrowWorkflow {

    private final BookStore bookStore;
    private final BorrowPolicyRouter policyRouter;
    private final BorrowRecordStore recordStore;

    protected AbstractBorrowWorkflow(
            BookStore bookStore,
            BorrowPolicyRouter policyRouter,
            BorrowRecordStore recordStore) {
        this.bookStore = Objects.requireNonNull(bookStore, "bookStore must not be null");
        this.policyRouter = Objects.requireNonNull(policyRouter, "policyRouter must not be null");
        this.recordStore = Objects.requireNonNull(recordStore, "recordStore must not be null");
    }

    public final BorrowRecord borrow(BorrowRequest request) {
        Objects.requireNonNull(request, "request must not be null");

        // 1. find book and 2. check borrowability before any state change or write.
        Book book = bookStore.require(request.bookId());
        book.ensureBorrowable();

        // 3. route by role and compute the loan period.
        int loanDays = policyRouter.route(request.role()).loanDays();

        // 4-5. mutate state and persist the successful record.
        book.markBorrowed();
        BorrowRecord record = new BorrowRecord(request.borrowerId(), request.bookId(), loanDays);
        recordStore.save(record);

        // 6. the single controlled extension point, reached only after a successful write.
        publishSuccess(record);
        return record;
    }

    public final void returnBook(String bookId) {
        Book book = bookStore.require(bookId);
        book.ensureReturnable();
        book.markReturned();
    }

    /** Hook: publish the borrow-success event. No-op in the plain workflow. */
    protected abstract void publishSuccess(BorrowRecord record);
}
