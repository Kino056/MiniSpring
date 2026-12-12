package edu.whu.minispring.library.event;

/** Observer contract implemented by D's notice and audit listeners. */
@FunctionalInterface
public interface BorrowListener {

    void onBorrowSucceeded(BorrowSucceededEvent event);
}
