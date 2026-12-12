package edu.whu.minispring.library.notice;

/**
 * Library notice contract. D implements this with a mock mail sender and with
 * {@code SmsNoticeAdapter}, both registered under the name "libraryNotice".
 */
@FunctionalInterface
public interface NoticeSender {

    void send(String recipient, String message);
}
