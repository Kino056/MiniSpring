package edu.whu.minispring.library.event;

import edu.whu.minispring.library.domain.BorrowRecord;

import java.util.Objects;

/** Synchronous event published once after a borrow succeeds. */
public record BorrowSucceededEvent(BorrowRecord record) {

    public BorrowSucceededEvent {
        Objects.requireNonNull(record, "record must not be null");
    }
}
