package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.List;

public final class LegacySmsClient {
    private final List<SentNotice> calls = new ArrayList<>();
    private final boolean accepted;

    public LegacySmsClient() {
        this(true);
    }

    LegacySmsClient(boolean accepted) {
        this.accepted = accepted;
    }

    public boolean pushText(String phone, String text) {
        calls.add(new SentNotice(phone, text));
        return accepted;
    }

    List<SentNotice> calls() {
        return List.copyOf(calls);
    }
}
