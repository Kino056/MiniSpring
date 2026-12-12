package edu.whu.minispring.tests.business;

import edu.whu.minispring.library.domain.Book;
import edu.whu.minispring.library.domain.BookStateException;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;
import edu.whu.minispring.library.domain.BorrowerRole;
import edu.whu.minispring.library.domain.MaintenanceState;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowSucceededEvent;
import edu.whu.minispring.library.workflow.BookStore;
import edu.whu.minispring.library.workflow.BorrowPolicyRouter;
import edu.whu.minispring.library.workflow.BorrowRecordStore;
import edu.whu.minispring.library.workflow.LibraryBorrowWorkflow;
import edu.whu.minispring.library.workflow.StudentPolicy;
import edu.whu.minispring.library.workflow.TeacherPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** L01-L05: pure business tests that construct objects directly, without a container. */
class LibraryBusinessTest {

    private BookStore bookStore;
    private BorrowRecordStore recordStore;
    private BorrowEventPublisher publisher;
    private LibraryBorrowWorkflow workflow;
    private List<BorrowSucceededEvent> publishedEvents;

    @BeforeEach
    void setUp() {
        bookStore = new BookStore();
        bookStore.add(new Book("B-001"));                         // AVAILABLE
        bookStore.add(new Book("B-002", MaintenanceState.INSTANCE)); // MAINTENANCE
        recordStore = new BorrowRecordStore();
        publisher = new BorrowEventPublisher();
        publishedEvents = new ArrayList<>();
        publisher.addListener(publishedEvents::add);
        BorrowPolicyRouter router = new BorrowPolicyRouter(new StudentPolicy(), new TeacherPolicy());
        workflow = new LibraryBorrowWorkflow(bookStore, router, recordStore, publisher);
    }

    @Test
    @DisplayName("L01: student borrow gets 14 days and book becomes BORROWED")
    void studentBorrowUsesFourteenDays() {
        BorrowRecord record = workflow.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));

        assertEquals(14, record.loanDays());
        assertEquals("S01", record.borrowerId());
        assertEquals("B-001", record.bookId());
        assertEquals("BORROWED", bookStore.require("B-001").stateName());
        assertEquals(1, recordStore.count());
    }

    @Test
    @DisplayName("L02: teacher borrow gets 30 days")
    void teacherBorrowUsesThirtyDays() {
        BorrowRecord record = workflow.borrow(new BorrowRequest("T01", BorrowerRole.TEACHER, "B-001"));

        assertEquals(30, record.loanDays());
        assertEquals(1, recordStore.count());
    }

    @Test
    @DisplayName("L03: second borrow of a borrowed book is rejected with no side effects")
    void repeatedBorrowIsRejectedWithoutSideEffects() {
        workflow.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));

        assertThrows(BookStateException.class,
                () -> workflow.borrow(new BorrowRequest("S02", BorrowerRole.TEACHER, "B-001")));

        assertEquals(1, recordStore.count());
        assertEquals("BORROWED", bookStore.require("B-001").stateName());
        assertEquals(1, publishedEvents.size());
    }

    @Test
    @DisplayName("L04: maintenance book is rejected; return restores AVAILABLE and allows re-borrow")
    void maintenanceRejectedAndReturnAllowsReborrow() {
        assertThrows(BookStateException.class,
                () -> workflow.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-002")));
        assertEquals(0, recordStore.count());
        assertEquals("MAINTENANCE", bookStore.require("B-002").stateName());
        assertEquals(0, publishedEvents.size());

        BorrowRecord first = workflow.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));
        workflow.returnBook("B-001");
        assertEquals("AVAILABLE", bookStore.require("B-001").stateName());

        BorrowRecord second = workflow.borrow(new BorrowRequest("T01", BorrowerRole.TEACHER, "B-001"));
        assertEquals("BORROWED", bookStore.require("B-001").stateName());
        assertEquals(2, recordStore.count());
        assertEquals(14, first.loanDays());
        assertEquals(30, second.loanDays());
    }

    @Test
    @DisplayName("L05: rejected return on AVAILABLE/MAINTENANCE keeps state and records unchanged")
    void rejectedReturnKeepsStateAndRecords() {
        assertThrows(BookStateException.class, () -> workflow.returnBook("B-001"));
        assertThrows(BookStateException.class, () -> workflow.returnBook("B-002"));

        assertEquals("AVAILABLE", bookStore.require("B-001").stateName());
        assertEquals("MAINTENANCE", bookStore.require("B-002").stateName());
        assertEquals(0, recordStore.count());
        assertEquals(0, publishedEvents.size());
    }

    @Test
    @DisplayName("T16 publish side: exactly one event per successful borrow, carrying the exact record")
    void successfulBorrowPublishesExactlyOneEvent() {
        BorrowRecord record = workflow.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));

        assertEquals(1, publishedEvents.size());
        assertSame(record, publishedEvents.getFirst().record());
    }
}
