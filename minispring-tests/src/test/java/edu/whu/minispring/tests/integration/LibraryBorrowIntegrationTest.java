package edu.whu.minispring.tests.integration;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.scope.ScopeType;
import edu.whu.minispring.library.LibraryOperations;
import edu.whu.minispring.library.domain.Book;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;
import edu.whu.minispring.library.domain.BorrowerRole;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowListener;
import edu.whu.minispring.library.event.BorrowSucceededEvent;
import edu.whu.minispring.library.workflow.BookStore;
import edu.whu.minispring.library.workflow.BorrowRecordStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T15 integration: assemble the library module through a real
 * MiniApplicationContext, access the service by its business interface, and
 * verify event listeners plus the AOP trajectory.
 *
 * <p>Named LibraryBorrowIntegrationTest so D can use LibraryIntegrationTest
 * for the T16/T18 assembly with notice + audit + SMS channels.
 */
class LibraryBorrowIntegrationTest {

    @Test
    @DisplayName("T15: real-container assembly borrows by interface, notifies listeners and proxies the service")
    void realContainerAssemblySupportsBorrowWithEventsAndProxy() {
        List<BorrowSucceededEvent> notifications = new ArrayList<>();
        List<BorrowSucceededEvent> audits = new ArrayList<>();

        try (MiniApplicationContext context = new MiniApplicationContext()) {
            context.register("bookStore", BookStore.class, ScopeType.SINGLETON);
            context.register("borrowRecordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
            context.register("studentPolicy",
                    edu.whu.minispring.library.workflow.StudentPolicy.class, ScopeType.SINGLETON);
            context.register("teacherPolicy",
                    edu.whu.minispring.library.workflow.TeacherPolicy.class, ScopeType.SINGLETON);
            context.register("policyRouter",
                    edu.whu.minispring.library.workflow.BorrowPolicyRouter.class, ScopeType.SINGLETON);
            context.register("borrowPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
            context.register("borrowWorkflow",
                    edu.whu.minispring.library.workflow.LibraryBorrowWorkflow.class, ScopeType.SINGLETON);
            context.register("libraryService",
                    edu.whu.minispring.library.LibraryService.class, ScopeType.SINGLETON);
            context.start();

            BookStore bookStore = context.getBean(BookStore.class);
            bookStore.add(new Book("B-001"));

            BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
            BorrowListener notice = notifications::add;
            BorrowListener audit = audits::add;
            publisher.addListener(audit);
            publisher.addListener(notice);

            LibraryOperations library = context.getBean(LibraryOperations.class);
            assertTrue(Proxy.isProxyClass(library.getClass()));
            assertFalse(library instanceof edu.whu.minispring.library.LibraryService);

            BorrowRecord record = library.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001"));

            assertEquals(14, record.loanDays());
            assertEquals(1, context.getBean(BorrowRecordStore.class).count());
            assertEquals(1, notifications.size());
            assertEquals(1, audits.size());
            assertSame(record, notifications.getFirst().record());
            assertSame(record, audits.getFirst().record());

            List<String> phases = context.getInvocationEvents().stream()
                    .map(InvocationEvent::phase)
                    .toList();
            // The framework chain emits four phases; "target" is emitted only by
            // test beans that explicitly record it, not by the interceptors.
            assertEquals(
                    List.of("log-enter", "timer-start", "timer-end", "log-exit"),
                    phases);
            // Four explicit external getBean calls above; getBeanAccessStats() is not counted.
            assertEquals(
                    new edu.whu.minispring.core.factory.BeanAccessStats(4, 4, 0),
                    context.getBeanAccessStats());
        }
    }
}
