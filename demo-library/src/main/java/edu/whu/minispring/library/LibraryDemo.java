package edu.whu.minispring.library;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.library.domain.Book;
import edu.whu.minispring.library.domain.BorrowRequest;
import edu.whu.minispring.library.domain.BorrowerRole;
import edu.whu.minispring.library.domain.MaintenanceState;
import edu.whu.minispring.library.event.AuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.NoticeListener;
import edu.whu.minispring.library.notice.EmailNoticeSender;
import edu.whu.minispring.library.notice.LegacySmsClient;
import edu.whu.minispring.library.notice.SmsNoticeAdapter;
import edu.whu.minispring.library.workflow.BookStore;
import edu.whu.minispring.library.workflow.BorrowPolicyRouter;
import edu.whu.minispring.library.workflow.BorrowRecordStore;
import edu.whu.minispring.library.workflow.LibraryBorrowWorkflow;
import edu.whu.minispring.library.workflow.StudentPolicy;
import edu.whu.minispring.library.workflow.TeacherPolicy;

import static edu.whu.minispring.core.scope.ScopeType.SINGLETON;

public final class LibraryDemo {
    private LibraryDemo() {}

    public static MiniApplicationContext startWithEmail() {
        MiniApplicationContext context = registerLibrary();
        context.register("libraryNotice", EmailNoticeSender.class, SINGLETON);
        return start(context);
    }

    public static MiniApplicationContext startWithSms() {
        MiniApplicationContext context = registerLibrary();
        context.register("legacySmsClient", LegacySmsClient.class, SINGLETON);
        context.register("libraryNotice", SmsNoticeAdapter.class, SINGLETON);
        return start(context);
    }

    private static MiniApplicationContext registerLibrary() {
        MiniApplicationContext context = new MiniApplicationContext();
        context.register("bookStore", BookStore.class, SINGLETON);
        context.register("borrowRecordStore", BorrowRecordStore.class, SINGLETON);
        context.register("studentPolicy", StudentPolicy.class, SINGLETON);
        context.register("teacherPolicy", TeacherPolicy.class, SINGLETON);
        context.register("policyRouter", BorrowPolicyRouter.class, SINGLETON);
        context.register("borrowPublisher", BorrowEventPublisher.class, SINGLETON);
        context.register("borrowWorkflow", LibraryBorrowWorkflow.class, SINGLETON);
        context.register("libraryService", LibraryService.class, SINGLETON);
        context.register("auditListener", AuditListener.class, SINGLETON);
        context.register("noticeListener", NoticeListener.class, SINGLETON);
        return context;
    }

    private static MiniApplicationContext start(MiniApplicationContext context) {
        context.start();
        context.getBean(BookStore.class)
                .add(new Book("B-001"))
                .add(new Book("B-002"))
                .add(new Book("B-MAINT", MaintenanceState.INSTANCE));
        BorrowEventPublisher publisher = context.getBean(BorrowEventPublisher.class);
        publisher.addListener(context.getBean(AuditListener.class));
        publisher.addListener(context.getBean(NoticeListener.class));
        return context;
    }

    public static void main(String[] args) {
        boolean sms = args.length > 0 && "sms".equals(args[0]);
        try (MiniApplicationContext context = sms ? startWithSms() : startWithEmail()) {
            LibraryOperations library = context.getBean(LibraryOperations.class);
            String recipient = sms ? "13800138000" : "S01";
            System.out.println("通知渠道 " + (sms ? "模拟短信" : "模拟邮件"));
            System.out.println(library.borrow(new BorrowRequest(recipient, BorrowerRole.STUDENT, "B-001")));
            System.out.println("审计 " + context.getBean(AuditListener.class).snapshot());
            System.out.println("监控 " + context.getInvocationEvents());
        }
    }
}
