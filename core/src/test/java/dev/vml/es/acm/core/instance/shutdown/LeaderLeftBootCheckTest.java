package dev.vml.es.acm.core.instance.shutdown;

import static dev.vml.es.acm.core.instance.shutdown.TopologyEvents.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.apache.sling.discovery.TopologyEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.MessageFormatter;
import uk.org.lidalia.slf4jext.Level;
import uk.org.lidalia.slf4jtest.TestLoggerFactory;

class LeaderLeftBootCheckTest {

    private final LeaderLeftBootCheck check = new LeaderLeftBootCheck();

    private final AtomicInteger readinessChecks = new AtomicInteger();

    @AfterEach
    void clearLogs() {
        TestLoggerFactory.clear();
    }

    @Test
    void shouldBootWhenLeaderLeftAndLocalBecameLeader() {
        boolean enforced = true;

        assertTrue(check.shouldBoot(leaderLeftLocalBecameLeader(), ready(), enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + LEFT_INSTANCE + " - local instance is leader, booting automatic scripts"),
                infoLogs());
    }

    @Test
    void shouldLogAllLeftInstancesSortedInOneLine() {
        boolean enforced = true;

        assertTrue(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, false, LEFT_INSTANCE, LOCAL_INSTANCE, OTHER_INSTANCE),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE)),
                ready(),
                enforced));

        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + ", " + OTHER_INSTANCE
                        + "], previous leader: " + LEFT_INSTANCE
                        + " - local instance is leader, booting automatic scripts"),
                infoLogs());
    }

    @Test
    void shouldNotBootWhenLocalIsNotLeader() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, false, LEFT_INSTANCE, NEW_LEADER_INSTANCE, LOCAL_INSTANCE),
                        view(LOCAL_INSTANCE, false, NEW_LEADER_INSTANCE, LOCAL_INSTANCE)),
                ready(),
                enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + LEFT_INSTANCE + " - local instance is not leader, nothing to do"),
                infoLogs());
        assertEquals(0, readinessChecks.get());
    }

    @Test
    void shouldNotBootWhenPreviousLeaderStayedInCluster() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE, LEFT_INSTANCE),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE)),
                ready(),
                enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + LOCAL_INSTANCE + " - previous leader stayed in the cluster, nothing to do"),
                infoLogs());
        assertEquals(0, readinessChecks.get());
    }

    @Test
    void shouldNotBootWhenPreviousLeaderStayedAndLocalIsNotLeader() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, false, STAYING_LEADER_INSTANCE, LOCAL_INSTANCE, LEFT_INSTANCE),
                        view(LOCAL_INSTANCE, false, STAYING_LEADER_INSTANCE, LOCAL_INSTANCE)),
                ready(),
                enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + STAYING_LEADER_INSTANCE + " - previous leader stayed in the cluster, nothing to do"),
                infoLogs());
        assertEquals(0, readinessChecks.get());
    }

    @Test
    void shouldNotBootWhenLocalIsNotReady() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(leaderLeftLocalBecameLeader(), notReady(), enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + LEFT_INSTANCE + " - local instance is leader but not ready, nothing to do"),
                infoLogs());
    }

    @Test
    void shouldOnlyLogBootInLogOnlyMode() {
        boolean enforced = false;

        assertFalse(check.shouldBoot(leaderLeftLocalBecameLeader(), ready(), enforced));
        assertEquals(
                Collections.singletonList("Instances left the cluster: [" + LEFT_INSTANCE + "], previous leader: "
                        + LEFT_INSTANCE + " - local instance is leader, would boot automatic scripts (log only)"),
                infoLogs());
    }

    @Test
    void shouldNotBootWhenInstanceOnlyJoined() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE, JOINED_INSTANCE)),
                ready(),
                enforced));
        assertTrue(infoLogs().isEmpty());
        assertEquals(0, readinessChecks.get());
    }

    @Test
    void shouldNotBootWhenInstancesAreTheSame() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE, OTHER_INSTANCE),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE, OTHER_INSTANCE)),
                ready(),
                enforced));
        assertTrue(infoLogs().isEmpty());
    }

    @Test
    void shouldNotBootWhenOnlyPropertiesChanged() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                new TopologyEvent(
                        TopologyEvent.Type.PROPERTIES_CHANGED,
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE, LEFT_INSTANCE),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE)),
                ready(),
                enforced));
        assertTrue(infoLogs().isEmpty());
    }

    @Test
    void shouldNotBootWhenInstanceOfAnotherClusterLeft() {
        boolean enforced = true;

        assertFalse(check.shouldBoot(
                instanceChanged(
                        withOtherClusterInstance(view(LOCAL_INSTANCE, true, LOCAL_INSTANCE)),
                        view(LOCAL_INSTANCE, true, LOCAL_INSTANCE)),
                ready(),
                enforced));
        assertTrue(infoLogs().isEmpty());
    }

    private BooleanSupplier ready() {
        return () -> readinessChecks.incrementAndGet() > 0;
    }

    private BooleanSupplier notReady() {
        return () -> readinessChecks.incrementAndGet() < 0;
    }

    private List<String> infoLogs() {
        return TestLoggerFactory.getTestLogger(LeaderLeftBootCheck.class).getLoggingEvents().stream()
                .filter(event -> event.getLevel() == Level.INFO)
                .map(event -> MessageFormatter.arrayFormat(
                                event.getMessage(), event.getArguments().toArray())
                        .getMessage())
                .collect(Collectors.toList());
    }
}
