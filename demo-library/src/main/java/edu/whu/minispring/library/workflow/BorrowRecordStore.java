package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.BorrowRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** In-memory store of successful borrow records for querying and assertions. */
@Component
public final class BorrowRecordStore {

    private final List<BorrowRecord> records = new ArrayList<>();

    public void save(BorrowRecord record) {
        records.add(Objects.requireNonNull(record, "record must not be null"));
    }

    public List<BorrowRecord> snapshot() {
        return List.copyOf(records);
    }

    public int count() {
        return records.size();
    }
}
