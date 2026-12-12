package edu.whu.minispring.library;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;
import edu.whu.minispring.library.workflow.AbstractBorrowWorkflow;

import java.util.Objects;

/** Application service: a thin facade over the borrow workflow. */
@Component
public final class LibraryService implements LibraryOperations {

    private final AbstractBorrowWorkflow workflow;

    public LibraryService(AbstractBorrowWorkflow workflow) {
        this.workflow = Objects.requireNonNull(workflow, "workflow must not be null");
    }

    @Override
    @Monitored
    public BorrowRecord borrow(BorrowRequest request) {
        return workflow.borrow(request);
    }

    @Override
    public void returnBook(String bookId) {
        workflow.returnBook(bookId);
    }
}
