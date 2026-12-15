package edu.whu.minispring.tests.integration;

import edu.whu.minispring.core.MiniApplicationContext;
import edu.whu.minispring.core.aop.InvocationEvent;
import edu.whu.minispring.core.factory.BeanAccessStats;
import edu.whu.minispring.venue.CampusNoticeSender;
import edu.whu.minispring.venue.EmailNoticeSender;
import edu.whu.minispring.venue.SentNotice;
import edu.whu.minispring.venue.VenueDemo;
import edu.whu.minispring.venue.VenueOperations;
import edu.whu.minispring.venue.VenueStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VenueIntegrationTest {
    @Test
    @DisplayName("T14 / V01: venue reservation writes one record and selects the email sender")
    void reservesVenueAndNotifiesOnlyTheLeaderByEmail() {
        try (MiniApplicationContext context = VenueDemo.start()) {
            VenueOperations venue = context.getBean(VenueOperations.class);
            assertEquals(new BeanAccessStats(1, 1, 0), context.getBeanAccessStats());
            assertEquals(0, venue.getRegisteredCount());

            String receipt = venue.reserve("A-801", "教学楼 201", "小林");

            assertEquals("场地已登记:A-801:教学楼 201", receipt);
            assertEquals(1, venue.getRegisteredCount());
            assertEquals(List.of("A-801:教学楼 201"), context.getBean(VenueStore.class).snapshot());
            assertEquals(List.of(new SentNotice("小林", receipt)),
                    context.getBean(EmailNoticeSender.class).snapshot());
            assertTrue(context.getBean(CampusNoticeSender.class).snapshot().isEmpty());
        }
    }

    @Test
    @DisplayName("T14 / V02: named and typed lookups reuse the monitored singleton")
    void reusesSingletonProxyAndMonitorsOnlyReserve() {
        try (MiniApplicationContext context = VenueDemo.start()) {
            VenueOperations venue = context.getBean(VenueOperations.class);
            assertTrue(Proxy.isProxyClass(venue.getClass()));
            assertSame(venue, context.getBean(VenueOperations.class));
            assertSame(venue, context.getBean("venueService"));

            venue.reserve("A-801", "教学楼 201", "小林");
            assertEquals(1, venue.getRegisteredCount());

            List<InvocationEvent> events = context.getInvocationEvents();
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"),
                    events.stream().map(InvocationEvent::phase).toList());
            assertTrue(events.stream().allMatch(event -> event.methodName().equals("reserve")));
            assertTrue(events.get(2).elapsedNanos() >= 0);
        }
    }
}
