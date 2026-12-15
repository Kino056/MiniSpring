package edu.whu.minispring.tests.business;

import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.event.AuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowSucceededEvent;
import edu.whu.minispring.library.event.NoticeListener;
import edu.whu.minispring.library.notice.EmailNoticeSender;
import edu.whu.minispring.library.notice.SentNotice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LibraryListenersTest {
    @Test
    @DisplayName("T16: a successful event is handled once by the audit and notice listeners")
    void deliversOneAuditAndOneNoticeForOneEvent() {
        BorrowEventPublisher publisher = new BorrowEventPublisher();
        AuditListener audit = new AuditListener();
        EmailNoticeSender email = new EmailNoticeSender();
        publisher.addListener(audit);
        publisher.addListener(new NoticeListener(email));

        BorrowSucceededEvent event = new BorrowSucceededEvent(new BorrowRecord("T01", "B-002", 30));
        publisher.publish(event);

        assertEquals(List.of(event), audit.snapshot());
        assertEquals(List.of(new SentNotice("T01", "借阅成功:B-002:30天")), email.snapshot());
    }
}
