package edu.whu.minispring.library.event;

import java.util.ArrayList;
import java.util.List;

public final class AuditListener implements BorrowListener {
    private final List<BorrowSucceededEvent> events = new ArrayList<>();

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        events.add(event);
    }

    public List<BorrowSucceededEvent> snapshot() {
        return List.copyOf(events);
    }
}
