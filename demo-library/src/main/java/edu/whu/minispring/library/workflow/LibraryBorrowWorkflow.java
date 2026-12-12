package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowSucceededEvent;

import java.util.Objects;

/** Concrete workflow: publishes a synchronous BorrowSucceededEvent on success. */
@Component
public final class LibraryBorrowWorkflow extends AbstractBorrowWorkflow {

    private final BorrowEventPublisher publisher;

    public LibraryBorrowWorkflow(
            BookStore bookStore,
            BorrowPolicyRouter policyRouter,
            BorrowRecordStore recordStore,
            BorrowEventPublisher publisher) {
        super(bookStore, policyRouter, recordStore);
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
    }

    @Override
    protected void publishSuccess(BorrowRecord record) {
        publisher.publish(new BorrowSucceededEvent(record));
    }
}
