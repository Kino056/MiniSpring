package edu.whu.minispring.library.notice;

public final class SmsNoticeAdapter implements NoticeSender {
    private final LegacySmsClient client;

    public SmsNoticeAdapter(LegacySmsClient client) {
        this.client = client;
    }

    @Override
    public void send(String recipient, String message) {
        if (!client.pushText(recipient, message)) {
            throw new NoticeDeliveryException("SMS delivery rejected for " + recipient);
        }
    }
}
