package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.List;

public final class EmailNoticeSender implements NoticeSender {
    private final List<SentNotice> notices = new ArrayList<>();

    @Override
    public void send(String recipient, String message) {
        notices.add(new SentNotice(recipient, message));
    }

    public List<SentNotice> snapshot() {
        return List.copyOf(notices);
    }
}
