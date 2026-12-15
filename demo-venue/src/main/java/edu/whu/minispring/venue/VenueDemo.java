package edu.whu.minispring.venue;

import edu.whu.minispring.core.MiniApplicationContext;

import static edu.whu.minispring.core.scope.ScopeType.SINGLETON;

public final class VenueDemo {
    private VenueDemo() {}

    public static MiniApplicationContext start() {
        MiniApplicationContext context = new MiniApplicationContext();
        context.register("venueStore", VenueStore.class, SINGLETON);
        context.register("campusNotice", CampusNoticeSender.class, SINGLETON);
        context.register("emailNotice", EmailNoticeSender.class, SINGLETON);
        context.register("venueService", VenueService.class, SINGLETON);
        context.start();
        return context;
    }

    public static void main(String[] args) {
        try (MiniApplicationContext context = start()) {
            VenueOperations venue = context.getBean(VenueOperations.class);
            System.out.println(venue.reserve("A-801", "教学楼 201", "小林"));
            System.out.println("登记总数 " + venue.getRegisteredCount());
            System.out.println("邮件 " + context.getBean(EmailNoticeSender.class).snapshot());
            System.out.println("监控 " + context.getInvocationEvents());
        }
    }
}
