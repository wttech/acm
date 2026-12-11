package dev.vml.es.acm.core.instance;

import dev.vml.es.acm.core.repo.LockInfo;
import dev.vml.es.acm.core.util.DateUtils;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Decides if automatic scripts boot again when the lock that kept a script from queueing expires. */
class LockExpiryBootCheck {

    private static final Logger LOG = LoggerFactory.getLogger(LockExpiryBootCheck.class);

    private final Map<String, Calendar> lockedScripts = new ConcurrentHashMap<>();

    /** A lock without an expiry time is not remembered: no boot can be planned for it. */
    void rememberLock(String scriptPath, LockInfo lock) {
        if (lock != null && lock.getLockedUntil() != null) {
            lockedScripts.put(scriptPath, lock.getLockedUntil());
        }
    }

    void forgetLocks() {
        lockedScripts.clear();
    }

    /**
     * Time in milliseconds until the earliest remembered lock expires. Empty when no remembered lock is active, ACM
     * only logs or another boot is scheduled.
     */
    OptionalLong findBootDelay(BooleanSupplier anotherBootScheduled, boolean enforced) {
        long now = System.currentTimeMillis();
        Optional<Map.Entry<String, Calendar>> earliest = findEarliestActiveLock(now);
        if (!earliest.isPresent()) {
            return OptionalLong.empty();
        }
        String scriptPath = earliest.get().getKey();
        Calendar lockedUntil = earliest.get().getValue();
        String lockedUntilText = DateUtils.toString(lockedUntil.getTime());
        if (!enforced) {
            LOG.info(
                    "Script '{}' is locked until {} - would boot automatic scripts again then (log only)",
                    scriptPath,
                    lockedUntilText);
            return OptionalLong.empty();
        }
        if (anotherBootScheduled.getAsBoolean()) {
            LOG.info(
                    "Script '{}' is locked until {} - another boot is scheduled, nothing to do",
                    scriptPath,
                    lockedUntilText);
            return OptionalLong.empty();
        }
        LOG.info("Script '{}' is locked until {} - booting automatic scripts again then", scriptPath, lockedUntilText);
        return OptionalLong.of(Math.max(0L, lockedUntil.getTimeInMillis() - now));
    }

    /**
     * Expired locks are skipped: a stale lock of a script not queued for another reason would plan a new boot after
     * every boot.
     */
    private Optional<Map.Entry<String, Calendar>> findEarliestActiveLock(long now) {
        return lockedScripts.entrySet().stream()
                .filter(lock -> lock.getValue().getTimeInMillis() > now)
                .min(Comparator.comparingLong(lock -> lock.getValue().getTimeInMillis()));
    }
}
