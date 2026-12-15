package edu.whu.minispring.library.notice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SmsNoticeAdapterTest {
    @Test
    @DisplayName("T17: forwards phone and text exactly once when the gateway accepts the SMS")
    void sendsExactlyOneSms() {
        LegacySmsClient client = new LegacySmsClient();
        NoticeSender adapter = new SmsNoticeAdapter(client);

        assertDoesNotThrow(() -> adapter.send("13800138000", "借阅成功:B-001:14天"));

        assertEquals(List.of(new SentNotice("13800138000", "借阅成功:B-001:14天")), client.calls());
    }

    @Test
    @DisplayName("T17 / L08: maps false to a recognizable delivery exception without retry")
    void mapsRejectedSmsToDeliveryException() {
        LegacySmsClient client = new LegacySmsClient(false);
        NoticeSender adapter = new SmsNoticeAdapter(client);

        assertThrows(NoticeDeliveryException.class,
                () -> adapter.send("13800138000", "借阅成功:B-001:14天"));

        assertEquals(List.of(new SentNotice("13800138000", "借阅成功:B-001:14天")), client.calls());
    }
}
