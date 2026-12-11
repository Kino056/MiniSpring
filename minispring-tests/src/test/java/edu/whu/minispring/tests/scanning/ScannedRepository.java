package edu.whu.minispring.tests.scanning;

import edu.whu.minispring.core.annotation.Component;

@Component
public final class ScannedRepository {

    public String value() {
        return "scanned-ready";
    }
}
