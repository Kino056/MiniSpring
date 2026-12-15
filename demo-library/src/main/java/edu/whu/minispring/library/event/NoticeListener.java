package edu.whu.minispring.library.event;

import edu.whu.minispring.core.annotation.Qualifier;
import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.notice.NoticeSender;

public final class NoticeListener implements BorrowListener {
    private final NoticeSender sender;

    public NoticeListener(@Qualifier("libraryNotice") NoticeSender sender) {
        this.sender = sender;
    }

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        BorrowRecord record = event.record();
        String message = "借阅成功:" + record.bookId() + ":" + record.loanDays() + "天";
        sender.send(record.borrowerId(), message);
    }
}
