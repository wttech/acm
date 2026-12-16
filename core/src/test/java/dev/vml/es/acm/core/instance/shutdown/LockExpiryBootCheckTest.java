package dev.vml.es.acm.core.instance.shutdown;

import static org.junit.jupiter.api.Assertions.*;

import dev.vml.es.acm.core.repo.LockInfo;
import dev.vml.es.acm.core.util.DateUtils;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.MessageFormatter;
import uk.org.lidalia.slf4jext.Level;
import uk.org.lidalia.slf4jtest.TestLoggerFactory;

class LockExpiryBootCheckTest {

    private static final String SCRIPT = "/conf/acm/settings/script/automatic/example.groovy";

    private static final String OTHER_SCRIPT = "/conf/acm/settings/script/automatic/other.groovy";

    private static final long HOUR = TimeUnit.HOURS.toMillis(1);

    private static final long TOLERANCE = TimeUnit.SECONDS.toMillis(10);

    private final LockExpiryBootCheck check = new LockExpiryBootCheck();

    private final AtomicInteger bootScheduledChecks = new AtomicInteger();

    @AfterEach
    void clearLogs() {
        TestLoggerFactory.clear();
    }

    @Test
    void shouldBootAgainWhenLockExpires() {
        boolean enforced = true;
        Calendar lockedUntil = inMillis(HOUR);

        check.rememberLock(SCRIPT, lock(lockedUntil));

        assertDelayAbout(HOUR, check.findBootDelay(noBootScheduled(), enforced));
        assertEquals(
                Collections.singletonList("Script '" + SCRIPT + "' is locked until " + format(lockedUntil)
                        + " - booting automatic scripts again then"),
                infoLogs());
    }

    @Test
    void shouldUseEarliestLockExpiry() {
        boolean enforced = true;
        Calendar earlier = inMillis(HOUR / 2);

        check.rememberLock(SCRIPT, lock(inMillis(HOUR)));
        check.rememberLock(OTHER_SCRIPT, lock(earlier));

        assertDelayAbout(HOUR / 2, check.findBootDelay(noBootScheduled(), enforced));
        assertEquals(
                Collections.singletonList("Script '" + OTHER_SCRIPT + "' is locked until " + format(earlier)
                        + " - booting automatic scripts again then"),
                infoLogs());
    }

    @Test
    void shouldNotBootAgainWhenNoScriptWasLocked() {
        boolean enforced = true;

        assertFalse(check.findBootDelay(noBootScheduled(), enforced).isPresent());
        assertEquals(Collections.emptyList(), infoLogs());
        assertEquals(0, bootScheduledChecks.get());
    }

    @Test
    void shouldIgnoreLockWithoutExpiry() {
        boolean enforced = true;

        check.rememberLock(SCRIPT, lock(null));
        check.rememberLock(OTHER_SCRIPT, null);

        assertFalse(check.findBootDelay(noBootScheduled(), enforced).isPresent());
        assertEquals(Collections.emptyList(), infoLogs());
    }

    @Test
    void shouldIgnoreLockThatAlreadyExpired() {
        boolean enforced = true;

        check.rememberLock(SCRIPT, lock(inMillis(-HOUR)));

        assertFalse(check.findBootDelay(noBootScheduled(), enforced).isPresent());
        assertEquals(Collections.emptyList(), infoLogs());
    }

    @Test
    void shouldNotBootAgainWhenAnotherBootIsScheduled() {
        boolean enforced = true;
        Calendar lockedUntil = inMillis(HOUR);

        check.rememberLock(SCRIPT, lock(lockedUntil));

        assertFalse(check.findBootDelay(bootScheduled(), enforced).isPresent());
        assertEquals(
                Collections.singletonList("Script '" + SCRIPT + "' is locked until " + format(lockedUntil)
                        + " - another boot is scheduled, nothing to do"),
                infoLogs());
    }

    @Test
    void shouldKeepLocksAfterDeciding() {
        boolean enforced = true;

        check.rememberLock(SCRIPT, lock(inMillis(HOUR)));
        check.findBootDelay(noBootScheduled(), enforced);

        assertDelayAbout(HOUR, check.findBootDelay(noBootScheduled(), enforced));
    }

    @Test
    void shouldForgetLocks() {
        boolean enforced = true;

        check.rememberLock(SCRIPT, lock(inMillis(HOUR)));
        check.forgetLocks();

        assertFalse(check.findBootDelay(noBootScheduled(), enforced).isPresent());
    }

    @Test
    void shouldOnlyLogWhenNotEnforced() {
        boolean enforced = false;
        Calendar lockedUntil = inMillis(HOUR);

        check.rememberLock(SCRIPT, lock(lockedUntil));

        assertFalse(check.findBootDelay(noBootScheduled(), enforced).isPresent());
        assertEquals(
                Collections.singletonList("Script '" + SCRIPT + "' is locked until " + format(lockedUntil)
                        + " - would boot automatic scripts again then (log only)"),
                infoLogs());
        assertEquals(0, bootScheduledChecks.get());
    }

    private static Calendar inMillis(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis() + millis);
        return calendar;
    }

    private static LockInfo lock(Calendar lockedUntil) {
        return new LockInfo(Calendar.getInstance(), lockedUntil);
    }

    private static String format(Calendar calendar) {
        return DateUtils.toString(calendar.getTime());
    }

    private static void assertDelayAbout(long expected, OptionalLong delay) {
        assertTrue(delay.isPresent());
        assertTrue(delay.getAsLong() <= expected && delay.getAsLong() > expected - TOLERANCE, "delay " + delay);
    }

    private BooleanSupplier noBootScheduled() {
        return () -> bootScheduledChecks.incrementAndGet() < 0;
    }

    private BooleanSupplier bootScheduled() {
        return () -> bootScheduledChecks.incrementAndGet() > 0;
    }

    private List<String> infoLogs() {
        return TestLoggerFactory.getTestLogger(LockExpiryBootCheck.class).getLoggingEvents().stream()
                .filter(event -> event.getLevel() == Level.INFO)
                .map(event -> MessageFormatter.arrayFormat(
                                event.getMessage(), event.getArguments().toArray())
                        .getMessage())
                .collect(Collectors.toList());
    }
}
