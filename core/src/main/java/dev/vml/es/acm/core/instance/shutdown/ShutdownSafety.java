package dev.vml.es.acm.core.instance.shutdown;

import dev.vml.es.acm.core.instance.HealthIssue;
import dev.vml.es.acm.core.instance.HealthIssueCategory;
import dev.vml.es.acm.core.instance.HealthIssueSeverity;
import dev.vml.es.acm.core.repo.LockInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.discovery.TopologyEvent;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component(immediate = true, service = ShutdownSafety.class)
@Designate(ocd = ShutdownSafety.Config.class)
public class ShutdownSafety {

    @ObjectClassDefinition(
            name = "AEM Content Manager - Instance Shutdown Safety (experimental)",
            description = "Keeps automatic scripts from starting on an instance that is shutting down and boots them"
                    + " again when the leader leaves the cluster or a lock that kept a script from booting expires.")
    public @interface Config {

        @AttributeDefinition(
                name = "Enabled",
                description = "Detects a shutting down instance, the leader leaving the cluster and locks that kept a"
                        + " script from booting, and only logs what ACM would do.")
        boolean enabled() default false;

        @AttributeDefinition(
                name = "Enforced",
                description = "Only with 'Enabled'. Acts instead of only logging: a boot waits while the instance is"
                        + " shutting down or not healthy yet, and automatic scripts boot again when the leader leaves"
                        + " the cluster or a lock that kept a script from booting expires.")
        boolean enforced() default false;

        @AttributeDefinition(
                name = "Health Check Tags",
                description = "Signals shutdown while a health check with one of these tags is CRITICAL, or once the"
                        + " health check service was available and is gone. AEM as a Cloud Service uses 'systemhealth'."
                        + " Such a check can also be CRITICAL while the instance starts, then the boot waits while it"
                        + " stays CRITICAL, within the scheduler's health check retries. Empty turns this signal off."
                        + " Has no effect where the Felix Health Check API is missing (classic AEM 6.5).")
        String[] healthCheckTags() default {"systemhealth"};

        @AttributeDefinition(
                name = "Shutdown Marker File",
                description = "Signals shutdown while this file exists. AEM as a Cloud Service creates it before"
                        + " an instance stops (not documented by Adobe). Other instances do not have it, so the check"
                        + " does nothing there. Empty turns this signal off.")
        String shutdownMarkerFile() default "/var/run/aem/shutdown";

        @AttributeDefinition(
                name = "Leader Left Boot Delay",
                description = "Time in milliseconds the new leader waits before booting automatic scripts after the"
                        + " previous leader left the cluster, so Sling can move that instance's queued jobs first. The"
                        + " scheduler's boot delay applies when it is longer. Between 0 and 120000.")
        long leaderLeftBootDelay() default 30_000L;
    }

    private static final Logger LOG = LoggerFactory.getLogger(ShutdownSafety.class);

    private static final long MAX_LEADER_LEFT_BOOT_DELAY = 120_000L;

    /** Tracked by name: a component referencing it would stay unsatisfied where the API is missing (AEM 6.5). */
    private static final String HEALTH_CHECK_EXECUTOR = "org.apache.felix.hc.api.execution.HealthCheckExecutor";

    private volatile Config config;

    private volatile TaggedHealthChecks taggedHealthChecks;

    private volatile boolean taggedHealthChecksLost;

    private volatile boolean taggedHealthChecksMissingLogged;

    private volatile boolean shutdownMarkerUncheckable;

    private final LeaderLeftBootCheck leaderLeftBootCheck = new LeaderLeftBootCheck();

    private final LockExpiryBootCheck lockExpiryBootCheck = new LockExpiryBootCheck();

    private ServiceTracker<Object, ServiceRegistration<TaggedHealthChecks>> healthCheckExecutorTracker;

    @Activate
    protected void activate(BundleContext bundleContext, Config config) {
        modified(config);
        healthCheckExecutorTracker = new ServiceTracker<>(
                bundleContext, HEALTH_CHECK_EXECUTOR, new TaggedHealthChecksRegistrar(bundleContext));
        healthCheckExecutorTracker.open();
    }

    @Deactivate
    protected void deactivate() {
        healthCheckExecutorTracker.close();
    }

    @Modified
    protected void modified(Config config) {
        this.config = config;
        this.shutdownMarkerUncheckable = false;
        this.taggedHealthChecksMissingLogged = false;
        if (isEnabled() && isLeaderLeftBootDelayOutOfRange()) {
            LOG.warn(
                    "Leader left boot delay {} ms is out of range. Using {} ms.",
                    config.leaderLeftBootDelay(),
                    limitLeaderLeftBootDelay());
        }
        logMode();
    }

    private boolean isLeaderLeftBootDelayOutOfRange() {
        return config.leaderLeftBootDelay() < 0 || config.leaderLeftBootDelay() > MAX_LEADER_LEFT_BOOT_DELAY;
    }

    private void logMode() {
        if (isEnabled()) {
            LOG.info(
                    "Instance shutdown safety is {}: health check tags {}, shutdown marker file '{}', leader left"
                            + " boot delay {} ms",
                    isEnforced() ? "enforced" : "enabled (log only)",
                    Arrays.toString(findHealthCheckTags()),
                    StringUtils.trimToEmpty(config.shutdownMarkerFile()),
                    limitLeaderLeftBootDelay());
        }
    }

    @Reference(
            cardinality = ReferenceCardinality.OPTIONAL,
            policy = ReferencePolicy.DYNAMIC,
            policyOption = ReferencePolicyOption.GREEDY)
    protected synchronized void bindTaggedHealthChecks(TaggedHealthChecks checks) {
        this.taggedHealthChecks = checks;
        this.taggedHealthChecksLost = false;
    }

    /** Also called on stop, so a waiting boot sees the checks as gone; a replacement is bound before. */
    protected synchronized void unbindTaggedHealthChecks(TaggedHealthChecks checks) {
        if (this.taggedHealthChecks == checks) {
            this.taggedHealthChecksLost = true;
            this.taggedHealthChecks = null;
        }
    }

    private boolean isEnabled() {
        return config.enabled();
    }

    /** When false, ACM only logs what it would do. */
    private boolean isEnforced() {
        return isEnabled() && config.enforced();
    }

    /** Empty when nothing boots; the scheduler's boot delay applies when it is longer. */
    public OptionalLong findLeaderLeftBootDelay(
            TopologyEvent event, BooleanSupplier localInstanceReady, long bootDelay) {
        if (!isEnabled() || !leaderLeftBootCheck.shouldBoot(event, localInstanceReady, isEnforced())) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(Math.max(bootDelay, limitLeaderLeftBootDelay()));
    }

    private long limitLeaderLeftBootDelay() {
        return Math.min(MAX_LEADER_LEFT_BOOT_DELAY, Math.max(0L, config.leaderLeftBootDelay()));
    }

    public void rememberLockOfNotQueuedScript(String scriptPath, Supplier<LockInfo> lockReader) {
        if (isEnabled()) {
            try {
                lockExpiryBootCheck.rememberLock(scriptPath, lockReader.get());
            } catch (RuntimeException e) {
                LOG.warn("Lock of script '{}' cannot be read: {}", scriptPath, e.toString());
            }
        }
    }

    public void forgetLocksOfNotQueuedScripts() {
        lockExpiryBootCheck.forgetLocks();
    }

    public OptionalLong findLockExpiryBootDelay(BooleanSupplier anotherBootScheduled) {
        return isEnabled()
                ? lockExpiryBootCheck.findBootDelay(anotherBootScheduled, isEnforced())
                : OptionalLong.empty();
    }

    /** Waits while the instance shuts down or is unhealthy; false when retries ran out or it was interrupted. */
    public boolean awaitBootAllowed(long retryMaxCount, long retryInterval) {
        for (long retryCount = 0; ; retryCount++) {
            List<HealthIssue> shutdownIssues = findShutdownIssues();
            if (shutdownIssues.isEmpty()) {
                if (retryCount > 0) {
                    LOG.info(
                            "Automatic scripts boot goes on after {} retries - instance is healthy and not shutting down",
                            retryCount);
                }
                return true;
            }
            if (!isEnforced()) {
                LOG.warn("Automatic scripts boot would wait (log only): {}", describe(shutdownIssues));
                return true;
            }
            if (retryCount >= retryMaxCount) {
                LOG.warn(
                        "Automatic scripts boot skipped after {} retries - instance is shutting down or not healthy: {}",
                        retryMaxCount,
                        describe(shutdownIssues));
                return false;
            }
            if (retryCount == 0) {
                LOG.warn(
                        "Automatic scripts boot waits - instance is shutting down or not healthy yet: {}",
                        describe(shutdownIssues));
            }
            try {
                Thread.sleep(retryInterval);
            } catch (InterruptedException e) {
                // not interrupted again: Sling then saves the job on this thread, which fails when interrupted
                LOG.warn("Automatic scripts boot interrupted while waiting for the instance");
                return false;
            }
        }
    }

    private List<String> describe(List<HealthIssue> issues) {
        return issues.stream()
                .map(issue ->
                        issue.getDetails() == null ? issue.getIssue() : issue.getIssue() + ": " + issue.getDetails())
                .collect(Collectors.toList());
    }

    private List<HealthIssue> findShutdownIssues() {
        if (!isEnabled()) {
            return Collections.emptyList();
        }
        List<HealthIssue> issues = new ArrayList<>();
        findShutdownMarkerIssue().ifPresent(issues::add);
        issues.addAll(findCriticalHealthChecks());
        return issues;
    }

    /** The marker file appears before the health checks turn CRITICAL, so it is the earlier signal. */
    private Optional<HealthIssue> findShutdownMarkerIssue() {
        String markerFile = StringUtils.trimToEmpty(config.shutdownMarkerFile());
        if (markerFile.isEmpty()) {
            return Optional.empty();
        }
        ShutdownMarkerFile.State state = new ShutdownMarkerFile(markerFile).check();
        warnWhenShutdownMarkerTurnsUncheckable(state, markerFile);
        if (state != ShutdownMarkerFile.State.EXISTS) {
            return Optional.empty();
        }
        return Optional.of(new HealthIssue(
                HealthIssueSeverity.CRITICAL,
                HealthIssueCategory.INSTANCE,
                "Shutdown marker file exists: " + markerFile,
                null));
    }

    private void warnWhenShutdownMarkerTurnsUncheckable(ShutdownMarkerFile.State state, String markerFile) {
        boolean uncheckable = state == ShutdownMarkerFile.State.UNKNOWN;
        if (uncheckable && !shutdownMarkerUncheckable) {
            LOG.warn("Shutdown marker file cannot be checked: {}", markerFile);
        }
        shutdownMarkerUncheckable = uncheckable;
    }

    /** Reads the lost flag last, so a service unbound right after answering still counts as gone. */
    private List<HealthIssue> findCriticalHealthChecks() {
        String[] tags = findHealthCheckTags();
        if (tags.length == 0) {
            return Collections.emptyList();
        }
        TaggedHealthChecks checks = taggedHealthChecks;
        List<HealthIssue> issues = checks == null ? Collections.emptyList() : readCriticalIssues(checks, tags);
        if (taggedHealthChecksLost) {
            return healthChecksLostIssue();
        }
        if (checks == null) {
            logTaggedHealthChecksMissingOnce();
        }
        return issues;
    }

    private String[] findHealthCheckTags() {
        String[] tags = config.healthCheckTags();
        return tags == null
                ? new String[0]
                : Arrays.stream(tags)
                        .map(StringUtils::trimToEmpty)
                        .filter(StringUtils::isNotEmpty)
                        .toArray(String[]::new);
    }

    /** Health checks that cannot be read count as CRITICAL, as a failed check does in the ACM health checker. */
    private List<HealthIssue> readCriticalIssues(TaggedHealthChecks checks, String[] tags) {
        try {
            return checks.findCriticalIssues(tags);
        } catch (RuntimeException e) {
            return Collections.singletonList(new HealthIssue(
                    HealthIssueSeverity.CRITICAL,
                    HealthIssueCategory.INSTANCE,
                    "Health checks cannot be read",
                    e.toString()));
        }
    }

    private List<HealthIssue> healthChecksLostIssue() {
        return Collections.singletonList(new HealthIssue(
                HealthIssueSeverity.CRITICAL, HealthIssueCategory.INSTANCE, "Health checks became unavailable", null));
    }

    private void logTaggedHealthChecksMissingOnce() {
        if (!taggedHealthChecksMissingLogged) {
            taggedHealthChecksMissingLogged = true;
            LOG.info("Health check wait on boot has no effect: no health check service (Felix Health Check API)"
                    + " is available");
        }
    }

    /** Registers the tagged health checks while a health check executor exists. */
    private static class TaggedHealthChecksRegistrar
            implements ServiceTrackerCustomizer<Object, ServiceRegistration<TaggedHealthChecks>> {

        private final BundleContext bundleContext;

        TaggedHealthChecksRegistrar(BundleContext bundleContext) {
            this.bundleContext = bundleContext;
        }

        @Override
        public ServiceRegistration<TaggedHealthChecks> addingService(ServiceReference<Object> reference) {
            Object executor = bundleContext.getService(reference);
            if (executor == null) {
                return null;
            }
            return bundleContext.registerService(TaggedHealthChecks.class, new FelixTaggedHealthChecks(executor), null);
        }

        @Override
        public void modifiedService(
                ServiceReference<Object> reference, ServiceRegistration<TaggedHealthChecks> registration) {
            // nothing to update
        }

        @Override
        public void removedService(
                ServiceReference<Object> reference, ServiceRegistration<TaggedHealthChecks> registration) {
            registration.unregister();
            bundleContext.ungetService(reference);
        }
    }
}
