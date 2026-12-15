package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.List;

public final class VenueStore {
    private final List<String> records = new ArrayList<>();

    public void save(String record) {
        records.add(record);
    }

    public List<String> snapshot() {
        return List.copyOf(records);
    }

    public int count() {
        return records.size();
    }
}
