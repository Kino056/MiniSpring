package edu.whu.minispring.library.notice;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.library.LibraryDemo;
import edu.whu.minispring.library.LibraryOperations;
import edu.whu.minispring.library.domain.BookStateException;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;
import edu.whu.minispring.library.domain.BorrowerRole;
import edu.whu.minispring.library.event.AuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowSucceededEvent;
import edu.whu.minispring.library.workflow.BookStore;
import edu.whu.minispring.library.workflow.BorrowRecordStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryIntegrationTest {
    private static final List<String> PHASES = List.of("log-enter", "timer-start", "timer-end", "log-exit");

    @Test
    @DisplayName("T16: email configuration delivers one audit and notice; refused borrows deliver neither")
    void emailsAndAuditsOnlyTheSuccessfulBorrow() {
        try (MiniApplicationContext context = LibraryDemo.startWithEmail()) {
            LibraryOperations library = context.getBean(LibraryOperations.class);
            BorrowRequest request = new BorrowRequest("S01", BorrowerRole.STUDENT, "B-001");
            BorrowRecord record = library.borrow(request);
            assertEquals(14, record.loanDays());

            assertThrows(BookStateException.class, () -> library.borrow(request));
            assertThrows(BookStateException.class, () ->
                    library.borrow(new BorrowRequest("S01", BorrowerRole.STUDENT, "B-MAINT")));

            assertEquals(2, context.getBean(BorrowEventPublisher.class).listenerCount());
            assertEquals(List.of(record), context.getBean(BorrowRecordStore.class).snapshot());
            assertEquals(List.of(new BorrowSucceededEvent(record)), context.getBean(AuditListener.class).snapshot());
            assertEquals(List.of(new SentNotice("S01", "借阅成功:B-001:14天")),
                    context.getBean(EmailNoticeSender.class).snapshot());
            BookStore books = context.getBean(BookStore.class);
            assertEquals("BORROWED", books.require("B-001").stateName());
            assertEquals("MAINTENANCE", books.require("B-MAINT").stateName());

            List<InvocationEvent> events = context.getInvocationEvents();
            assertEquals(12, events.size());
            for (int offset = 0; offset < events.size(); offset += PHASES.size()) {
                assertBorrowTrace(events.subList(offset, offset + PHASES.size()));
            }
        }
    }

    @Test
    @DisplayName("T18 / L06 / L07: a real proxied borrow uses the same workflow and the legacy SMS adapter")
    void borrowsThroughProxyWithSmsAndAudit() {
        try (MiniApplicationContext context = LibraryDemo.startWithSms()) {
            LibraryOperations library = context.getBean(LibraryOperations.class);
            assertTrue(Proxy.isProxyClass(library.getClass()));

            BorrowRecord record = library.borrow(new BorrowRequest("13800138000", BorrowerRole.TEACHER, "B-002"));

            assertEquals(new BorrowRecord("13800138000", "B-002", 30), record);
            assertEquals("BORROWED", context.getBean(BookStore.class).require("B-002").stateName());
            assertEquals(List.of(record), context.getBean(BorrowRecordStore.class).snapshot());
            assertEquals(List.of(new BorrowSucceededEvent(record)), context.getBean(AuditListener.class).snapshot());
            assertEquals(List.of(new SentNotice("13800138000", "借阅成功:B-002:30天")),
                    context.getBean(LegacySmsClient.class).calls());
            assertTrue(context.getBean(NoticeSender.class) instanceof SmsNoticeAdapter);
            assertBorrowTrace(context.getInvocationEvents());
        }
    }

    private static void assertBorrowTrace(List<InvocationEvent> events) {
        assertEquals(PHASES, events.stream().map(InvocationEvent::phase).toList());
        assertTrue(events.stream().allMatch(event -> event.methodName().equals("borrow")));
        assertTrue(events.get(2).elapsedNanos() >= 0);
    }
}
