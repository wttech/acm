package dev.vml.es.acm.core.instance.shutdown;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import dev.vml.es.acm.core.instance.HealthIssue;
import dev.vml.es.acm.core.instance.HealthIssueCategory;
import dev.vml.es.acm.core.instance.HealthIssueSeverity;
import dev.vml.es.acm.core.repo.LockInfo;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.felix.hc.api.execution.HealthCheckExecutionOptions;
import org.apache.felix.hc.api.execution.HealthCheckExecutor;
import org.apache.felix.hc.api.execution.HealthCheckSelector;
import org.apache.sling.testing.mock.osgi.MockOsgi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;
import org.slf4j.helpers.MessageFormatter;
import uk.org.lidalia.slf4jext.Level;
import uk.org.lidalia.slf4jtest.TestLoggerFactory;

class ShutdownSafetyTest {

    private static final String MISSING_HEALTH_CHECK_SERVICE =
            "Health check wait on boot has no effect: no health check service (Felix Health Check API) is available";

    private static final String SKIPPED_PREFIX =
            "Automatic scripts boot skipped after 0 retries - instance is shutting down or not healthy: ";

    private static final String CLOUD_SERVICE_SHUTDOWN_MARKER_FILE = "/var/run/aem/shutdown";

    private static final String SCRIPT = "/conf/acm/settings/script/automatic/example.groovy";

    private final BundleContext bundleContext = MockOsgi.newBundleContext();

    private final TaggedHealthChecks taggedHealthChecks = mock(TaggedHealthChecks.class);

    @TempDir
    Path tempDir;

    @AfterEach
    void clearLogs() {
        TestLoggerFactory.clear();
    }

    @Test
    void shouldBeDisabledByDefault() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(Collections.singletonMap("shutdownMarkerFile", marker.toString()));

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldOnlyLogWhenEnabled() throws Exception {
        Path marker = existingShutdownMarkerFile();
        Map<String, Object> logOnly = watching(marker.toString());
        logOnly.remove("enforced");
        ShutdownSafety shutdownSafety = activate(logOnly);

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertEquals(1, logs(Level.WARN).size());
    }

    @Test
    void shouldBeEnforcedWhenEnabledAndEnforced() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(watching(marker.toString()));

        assertFalse(shutdownSafety.awaitBootAllowed(0, 0));
    }

    @Test
    void shouldNotBeEnforcedWhenOnlyEnforcedIsSet() throws Exception {
        Path marker = existingShutdownMarkerFile();
        Map<String, Object> onlyEnforced = watching(marker.toString());
        onlyEnforced.remove("enabled");
        ShutdownSafety shutdownSafety = activate(onlyEnforced);

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldLogEnforcedModeOnActivation() {
        activate(enforced());

        assertEquals(
                Collections.singletonList("Instance shutdown safety is enforced: health check tags [systemhealth],"
                        + " shutdown marker file '" + missingShutdownMarkerFile() + "', leader left boot delay"
                        + " 30000 ms"),
                logs(Level.INFO));
    }

    @Test
    void shouldLogCloudServiceShutdownMarkerFileAsDefault() {
        activate(Collections.singletonMap("enabled", true));

        String modeLine = lastLog(Level.INFO);
        assertTrue(modeLine.contains("shutdown marker file '" + CLOUD_SERVICE_SHUTDOWN_MARKER_FILE + "'"), modeLine);
    }

    @Test
    void shouldLogLogOnlyModeOnActivation() throws Exception {
        Path marker = existingShutdownMarkerFile();
        Map<String, Object> logOnly = watching(marker.toString());
        logOnly.remove("enforced");

        activate(logOnly);

        assertEquals(
                Collections.singletonList("Instance shutdown safety is enabled (log only): health check tags"
                        + " [systemhealth], shutdown marker file '" + marker + "', leader left boot delay 30000 ms"),
                logs(Level.INFO));
    }

    @Test
    void shouldNotLogModeWhenDisabled() {
        Map<String, Object> onlyEnforced = enforced();
        onlyEnforced.remove("enabled");

        activate(onlyEnforced);

        assertTrue(logs(Level.INFO).isEmpty());
    }

    @Test
    void shouldFollowConfigurationChangesWithoutRestart() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(Collections.singletonMap("shutdownMarkerFile", marker.toString()));

        MockOsgi.modified(shutdownSafety, bundleContext, watching(marker.toString()));

        assertFalse(shutdownSafety.awaitBootAllowed(0, 0));
    }

    @Test
    void shouldAskSystemHealthChecksByDefault() {
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(enforced());

        shutdownIssues(shutdownSafety);

        verify(taggedHealthChecks).findCriticalIssues(aryEq(new String[] {"systemhealth"}));
    }

    @Test
    void shouldAskConfiguredHealthCheckTags() {
        healthChecksAreAvailable();
        Map<String, Object> customTags = enforced();
        customTags.put("healthCheckTags", new String[] {"systemhealth", "custom"});
        ShutdownSafety shutdownSafety = activate(customTags);

        shutdownIssues(shutdownSafety);

        verify(taggedHealthChecks).findCriticalIssues(aryEq(new String[] {"systemhealth", "custom"}));
    }

    @Test
    void shouldFindCriticalTaggedHealthChecks() {
        taggedHealthCheckIsCritical();
        ShutdownSafety shutdownSafety = activate(enforced());

        assertEquals(Collections.singletonList("Required paths check"), shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldNotAskHealthChecksWhenTagsAreEmpty() {
        taggedHealthCheckIsCritical();
        Map<String, Object> withoutTags = enforced();
        withoutTags.put("healthCheckTags", new String[0]);
        ShutdownSafety shutdownSafety = activate(withoutTags);

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        verifyNoInteractions(taggedHealthChecks);
    }

    @Test
    void shouldNotAskHealthChecksWhenTagsAreBlank() {
        taggedHealthCheckIsCritical();
        Map<String, Object> blankTags = enforced();
        blankTags.put("healthCheckTags", new String[] {"", " "});
        ShutdownSafety shutdownSafety = activate(blankTags);

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        verifyNoInteractions(taggedHealthChecks);
    }

    @Test
    void shouldAskOnlyHealthCheckTagsThatAreNotBlank() {
        healthChecksAreAvailable();
        Map<String, Object> tagsWithBlank = enforced();
        tagsWithBlank.put("healthCheckTags", new String[] {"systemhealth", " "});
        ShutdownSafety shutdownSafety = activate(tagsWithBlank);

        shutdownIssues(shutdownSafety);

        verify(taggedHealthChecks).findCriticalIssues(aryEq(new String[] {"systemhealth"}));
    }

    @Test
    void shouldAskHealthCheckTagsWithoutSurroundingSpaces() {
        healthChecksAreAvailable();
        Map<String, Object> tagsWithSpaces = enforced();
        tagsWithSpaces.put("healthCheckTags", new String[] {" systemhealth "});
        ShutdownSafety shutdownSafety = activate(tagsWithSpaces);

        shutdownIssues(shutdownSafety);

        verify(taggedHealthChecks).findCriticalIssues(aryEq(new String[] {"systemhealth"}));
    }

    @Test
    void shouldLogHealthCheckTagsInUseOnActivation() {
        Map<String, Object> tagsWithBlank = enforced();
        tagsWithBlank.put("healthCheckTags", new String[] {"", " systemhealth"});

        activate(tagsWithBlank);

        assertEquals(
                Collections.singletonList("Instance shutdown safety is enforced: health check tags [systemhealth],"
                        + " shutdown marker file '" + missingShutdownMarkerFile() + "', leader left boot delay"
                        + " 30000 ms"),
                logs(Level.INFO));
    }

    @Test
    void shouldFindCriticalIssueWhenHealthChecksCannotBeRead() {
        when(taggedHealthChecks.findCriticalIssues(any())).thenThrow(new IllegalStateException("Executor stopping"));
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(enforced());

        assertEquals(
                Collections.singletonList(
                        "Health checks cannot be read: java.lang.IllegalStateException: Executor stopping"),
                shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldFindNoIssueWhenHealthCheckServiceIsMissing() {
        ShutdownSafety shutdownSafety = activate(enforced());

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
    }

    @Test
    void shouldLogMissingHealthCheckServiceOnce() {
        ShutdownSafety shutdownSafety = activate(enforced());

        shutdownIssues(shutdownSafety);
        shutdownIssues(shutdownSafety);

        assertEquals(1, missingHealthCheckServiceLogs());
    }

    @Test
    void shouldNotLogMissingHealthCheckServiceWhenTagsAreEmpty() {
        Map<String, Object> withoutTags = enforced();
        withoutTags.put("healthCheckTags", new String[0]);
        ShutdownSafety shutdownSafety = activate(withoutTags);

        shutdownIssues(shutdownSafety);

        assertEquals(0, missingHealthCheckServiceLogs());
    }

    @Test
    void shouldFindShutdownMarkerFileWhenItExists() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(watching(marker.toString()));

        assertEquals(
                Collections.singletonList("Shutdown marker file exists: " + marker), shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldFindShutdownMarkerFileAndCriticalHealthChecksTogether() throws Exception {
        taggedHealthCheckIsCritical();
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(watching(marker.toString()));

        assertEquals(
                Arrays.asList("Shutdown marker file exists: " + marker, "Required paths check"),
                shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldFindNoShutdownIssuesWhenDisabled() throws Exception {
        taggedHealthCheckIsCritical();
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(Collections.singletonMap("shutdownMarkerFile", marker.toString()));

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        verifyNoInteractions(taggedHealthChecks);
        assertTrue(logs(Level.INFO).isEmpty());
    }

    @Test
    void shouldTreatBlankShutdownMarkerFileAsNotSet() {
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(watching("   "));

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldFindNoIssueWhenShutdownMarkerFileIsMissing() {
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety =
                activate(watching(tempDir.resolve("shutdown").toString()));

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
    }

    @Test
    void shouldFindNoIssueWhenShutdownMarkerFolderIsMissing() {
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety =
                activate(watching(tempDir.resolve("run/aem/shutdown").toString()));

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldFindNoIssueAndWarnOnceWhileShutdownMarkerFilePathIsInvalid() {
        String invalidMarkerPath = "/var/run/aem/shut\u0000down";
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(watching(invalidMarkerPath));

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        assertTrue(shutdownIssues(shutdownSafety).isEmpty());

        assertEquals(
                Collections.singletonList("Shutdown marker file cannot be checked: " + invalidMarkerPath),
                logs(Level.WARN));
    }

    @Test
    void shouldWarnAgainWhenShutdownMarkerFileCannotBeCheckedAgain() throws Exception {
        Assumptions.assumeFalse(File.separatorChar == '\\', "POSIX permissions only");
        Assumptions.assumeFalse("root".equals(System.getProperty("user.name")), "root reads every folder");
        Path closedFolder = Files.createDirectory(tempDir.resolve("closed"));
        Path markerInClosedFolder = closedFolder.resolve("shutdown");
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(watching(markerInClosedFolder.toString()));
        try {
            closedFolder.toFile().setExecutable(false, false);
            shutdownIssues(shutdownSafety);
            shutdownIssues(shutdownSafety);
            closedFolder.toFile().setExecutable(true, false);
            shutdownIssues(shutdownSafety);
            closedFolder.toFile().setExecutable(false, false);
            shutdownIssues(shutdownSafety);
        } finally {
            closedFolder.toFile().setExecutable(true, false);
        }

        assertEquals(
                Arrays.asList(
                        "Shutdown marker file cannot be checked: " + markerInClosedFolder,
                        "Shutdown marker file cannot be checked: " + markerInClosedFolder),
                logs(Level.WARN));
    }

    @Test
    void shouldWarnAgainWhenAnotherUncheckableShutdownMarkerFileIsConfigured() {
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(watching("/var/run/aem/shut\u0000down"));
        shutdownIssues(shutdownSafety);

        MockOsgi.modified(shutdownSafety, bundleContext, watching("/var/run/aem/other\u0000shutdown"));
        shutdownIssues(shutdownSafety);

        assertEquals(
                Arrays.asList(
                        "Shutdown marker file cannot be checked: /var/run/aem/shut\u0000down",
                        "Shutdown marker file cannot be checked: /var/run/aem/other\u0000shutdown"),
                logs(Level.WARN));
    }

    @Test
    void shouldAllowBootWhenNoShutdownSignal() {
        ShutdownSafety shutdownSafety = activate(enforced());
        healthChecksAreAvailable();

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldHoldBootWhileInstanceShutsDownWhenEnforced() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(watching(marker.toString()));

        assertFalse(shutdownSafety.awaitBootAllowed(2, 1));
        assertEquals(
                Arrays.asList(
                        "Automatic scripts boot waits - instance is shutting down or not healthy yet: [Shutdown"
                                + " marker file exists: "
                                + marker + "]",
                        "Automatic scripts boot skipped after 2 retries - instance is shutting down or not healthy:"
                                + " [Shutdown marker file exists: " + marker + "]"),
                logs(Level.WARN));
    }

    @Test
    void shouldWaitAndGoOnWhenHealthCheckIsCriticalOnlyWhileInstanceStarts() {
        when(taggedHealthChecks.findCriticalIssues(any()))
                .thenReturn(Collections.singletonList(new HealthIssue(
                        HealthIssueSeverity.CRITICAL, HealthIssueCategory.INSTANCE, "Required paths check", null)))
                .thenReturn(Collections.emptyList());
        healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activate(enforced());

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertEquals(
                Collections.singletonList("Automatic scripts boot waits - instance is shutting down or not healthy"
                        + " yet: [Required paths check]"),
                logs(Level.WARN));
        assertEquals(
                "Automatic scripts boot goes on after 1 retries - instance is healthy and not shutting down",
                lastLog(Level.INFO));
    }

    @Test
    void shouldSkipBootWhenHealthChecksBecomeUnavailableWhileWaiting() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());
        when(taggedHealthChecks.findCriticalIssues(any()))
                .thenReturn(Collections.singletonList(new HealthIssue(
                        HealthIssueSeverity.CRITICAL, HealthIssueCategory.INSTANCE, "Required paths check", null)))
                .thenAnswer(invocation -> {
                    healthChecksRegistration.unregister();
                    return Collections.emptyList();
                });

        assertFalse(shutdownSafety.awaitBootAllowed(3, 1));
        assertEquals(
                "Automatic scripts boot skipped after 3 retries - instance is shutting down or not healthy: [Health"
                        + " checks became unavailable]",
                lastLog(Level.WARN));
    }

    @Test
    void shouldSkipBootWhenHealthChecksBecameUnavailableBeforeBoot() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());

        healthChecksRegistration.unregister();

        assertEquals(Collections.singletonList("Health checks became unavailable"), shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldNotLogMissingHealthCheckServiceWhenHealthChecksBecameUnavailable() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());

        healthChecksRegistration.unregister();
        shutdownSafety.awaitBootAllowed(0, 0);

        assertEquals(0, missingHealthCheckServiceLogs());
    }

    @Test
    void shouldAllowBootWhenHealthChecksAreAvailableAgain() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());

        healthChecksRegistration.unregister();
        healthChecksAreAvailable();

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
    }

    @Test
    void shouldAllowBootWhenHealthChecksServiceIsReplaced() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());

        bundleContext.registerService(
                TaggedHealthChecks.class,
                mock(TaggedHealthChecks.class),
                new Hashtable<>(Collections.singletonMap(Constants.SERVICE_RANKING, 1)));
        healthChecksRegistration.unregister();

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldWarnThatBootWouldWaitWhenHealthChecksBecomeUnavailableInLogOnlyMode() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enabled());

        healthChecksRegistration.unregister();

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertEquals(
                Collections.singletonList(
                        "Automatic scripts boot would wait (log only): [Health checks became unavailable]"),
                logs(Level.WARN));
    }

    @Test
    void shouldAllowBootWhenHealthChecksBecomeUnavailableAndTagsAreEmpty() {
        ServiceRegistration<TaggedHealthChecks> healthChecksRegistration = healthChecksAreAvailable();
        Map<String, Object> withoutTags = enforced();
        withoutTags.put("healthCheckTags", new String[0]);
        ShutdownSafety shutdownSafety = activateInServiceRegistry(withoutTags);

        healthChecksRegistration.unregister();

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
    }

    @Test
    void shouldUseHealthCheckExecutorOnceItIsRegistered() {
        HealthCheckExecutor executor = mock(HealthCheckExecutor.class);
        when(executor.execute(any(HealthCheckSelector.class), any(HealthCheckExecutionOptions.class)))
                .thenReturn(Collections.emptyList());
        ShutdownSafety shutdownSafety = activateInServiceRegistry(enforced());

        ServiceRegistration<HealthCheckExecutor> executorRegistration =
                bundleContext.registerService(HealthCheckExecutor.class, executor, null);

        assertTrue(shutdownIssues(shutdownSafety).isEmpty());
        verify(executor).execute(any(HealthCheckSelector.class), any(HealthCheckExecutionOptions.class));
        assertEquals(0, missingHealthCheckServiceLogs());

        executorRegistration.unregister();

        assertEquals(Collections.singletonList("Health checks became unavailable"), shutdownIssues(shutdownSafety));
    }

    @Test
    void shouldStopWaitingWhenInterrupted() throws Exception {
        Path marker = existingShutdownMarkerFile();
        ShutdownSafety shutdownSafety = activate(watching(marker.toString()));

        Thread.currentThread().interrupt();
        boolean allowed = shutdownSafety.awaitBootAllowed(3, 1);

        assertFalse(Thread.interrupted());
        assertFalse(allowed);
        assertEquals("Automatic scripts boot interrupted while waiting for the instance", lastLog(Level.WARN));
    }

    @Test
    void shouldWarnThatBootWouldWaitOnEveryBootInLogOnlyMode() throws Exception {
        Path marker = existingShutdownMarkerFile();
        Map<String, Object> logOnly = watching(marker.toString());
        logOnly.remove("enforced");
        ShutdownSafety shutdownSafety = activate(logOnly);

        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));
        assertTrue(shutdownSafety.awaitBootAllowed(3, 1));

        String wouldWait =
                "Automatic scripts boot would wait (log only): [Shutdown marker file exists: " + marker + "]";
        assertEquals(Arrays.asList(wouldWait, wouldWait), logs(Level.WARN));
    }

    @Test
    void shouldBootWhenLeaderLeftAndEnforced() {
        ShutdownSafety shutdownSafety = activate(enforced());

        assertTrue(shutdownSafety
                .findLeaderLeftBootDelay(TopologyEvents.leaderLeftLocalBecameLeader(), () -> true, 0L)
                .isPresent());
    }

    @Test
    void shouldIgnoreLeaderLeftWhenDisabled() {
        Map<String, Object> onlyEnforced = enforced();
        onlyEnforced.remove("enabled");
        ShutdownSafety shutdownSafety = activate(onlyEnforced);

        assertFalse(shutdownSafety
                .findLeaderLeftBootDelay(
                        TopologyEvents.leaderLeftLocalBecameLeader(), () -> fail("readiness checked"), 0L)
                .isPresent());
        assertTrue(logs(Level.INFO).isEmpty());
    }

    @Test
    void shouldBootAgainWhenLockExpiresAndEnforced() {
        ShutdownSafety shutdownSafety = activate(enforced());

        shutdownSafety.rememberLockOfNotQueuedScript(SCRIPT, () -> lockedFor(TimeUnit.HOURS.toMillis(1)));

        assertTrue(shutdownSafety.findLockExpiryBootDelay(() -> false).isPresent());
    }

    @Test
    void shouldNotReadLockWhenDisabled() {
        Map<String, Object> onlyEnforced = enforced();
        onlyEnforced.remove("enabled");
        ShutdownSafety shutdownSafety = activate(onlyEnforced);

        shutdownSafety.rememberLockOfNotQueuedScript(SCRIPT, () -> fail("lock read"));

        assertFalse(shutdownSafety
                .findLockExpiryBootDelay(() -> fail("boot schedule checked"))
                .isPresent());
    }

    @Test
    void shouldNotRememberLockThatCannotBeRead() {
        ShutdownSafety shutdownSafety = activate(enforced());

        shutdownSafety.rememberLockOfNotQueuedScript(SCRIPT, () -> {
            throw new IllegalStateException("repository unavailable");
        });

        assertEquals(
                "Lock of script '" + SCRIPT + "' cannot be read: java.lang.IllegalStateException: repository"
                        + " unavailable",
                lastLog(Level.WARN));
        assertFalse(shutdownSafety.findLockExpiryBootDelay(() -> false).isPresent());
    }

    @Test
    void shouldNotBootWhenLeaderLeftInLogOnlyMode() {
        ShutdownSafety shutdownSafety = activate(enabled());

        assertFalse(shutdownSafety
                .findLeaderLeftBootDelay(TopologyEvents.leaderLeftLocalBecameLeader(), () -> true, 0L)
                .isPresent());
    }

    @Test
    void shouldNotBootWhenLockExpiresInLogOnlyMode() {
        ShutdownSafety shutdownSafety = activate(enabled());

        shutdownSafety.rememberLockOfNotQueuedScript(SCRIPT, () -> lockedFor(TimeUnit.HOURS.toMillis(1)));

        assertFalse(shutdownSafety
                .findLockExpiryBootDelay(() -> fail("boot schedule checked"))
                .isPresent());
    }

    @Test
    void shouldForgetLocksOfNotQueuedScripts() {
        ShutdownSafety shutdownSafety = activate(enforced());
        shutdownSafety.rememberLockOfNotQueuedScript(SCRIPT, () -> lockedFor(TimeUnit.HOURS.toMillis(1)));

        shutdownSafety.forgetLocksOfNotQueuedScripts();

        assertFalse(shutdownSafety.findLockExpiryBootDelay(() -> false).isPresent());
    }

    @Test
    void shouldLogMissingHealthCheckServiceAgainAfterConfigurationChange() {
        ShutdownSafety shutdownSafety = activate(enforced());
        shutdownIssues(shutdownSafety);

        MockOsgi.modified(shutdownSafety, bundleContext, enforced());
        shutdownIssues(shutdownSafety);

        assertEquals(2, missingHealthCheckServiceLogs());
    }

    @Test
    void shouldUseBootDelayWhenItIsLongerThanLeaderLeftBootDelay() {
        ShutdownSafety shutdownSafety = activate(enforced());

        assertEquals(60_000L, leaderLeftBootDelay(shutdownSafety, 60_000L));
    }

    @Test
    void shouldWarnWhenLeaderLeftBootDelayIsOutOfRange() {
        Map<String, Object> negativeDelay = enabled();
        negativeDelay.put("leaderLeftBootDelay", -1L);

        activate(negativeDelay);

        assertEquals(
                Collections.singletonList("Leader left boot delay -1 ms is out of range. Using 0 ms."),
                logs(Level.WARN));
    }

    @Test
    void shouldNotWarnAboutLeaderLeftBootDelayWhenDisabled() {
        activate(Collections.singletonMap("leaderLeftBootDelay", -1L));

        assertTrue(logs(Level.WARN).isEmpty());
    }

    @Test
    void shouldBootThirtySecondsAfterLeaderLeftByDefault() {
        ShutdownSafety shutdownSafety = activate(enforced());

        assertEquals(30_000L, leaderLeftBootDelay(shutdownSafety, 0L));
    }

    @Test
    void shouldUseConfiguredLeaderLeftBootDelay() {
        ShutdownSafety shutdownSafety = activate(enforcedWithLeaderLeftBootDelay(45_000L));

        assertEquals(45_000L, leaderLeftBootDelay(shutdownSafety, 0L));
    }

    @Test
    void shouldRaiseNegativeLeaderLeftBootDelayToZero() {
        ShutdownSafety shutdownSafety = activate(enforcedWithLeaderLeftBootDelay(-1L));

        assertEquals(0L, leaderLeftBootDelay(shutdownSafety, 0L));
    }

    @Test
    void shouldLowerTooLongLeaderLeftBootDelayToTwoMinutes() {
        ShutdownSafety shutdownSafety = activate(enforcedWithLeaderLeftBootDelay(Long.MAX_VALUE));

        assertEquals(120_000L, leaderLeftBootDelay(shutdownSafety, 0L));
    }

    private Map<String, Object> enforcedWithLeaderLeftBootDelay(long delay) {
        Map<String, Object> props = enforced();
        props.put("leaderLeftBootDelay", delay);
        return props;
    }

    private long leaderLeftBootDelay(ShutdownSafety shutdownSafety, long bootDelay) {
        return shutdownSafety
                .findLeaderLeftBootDelay(TopologyEvents.leaderLeftLocalBecameLeader(), () -> true, bootDelay)
                .getAsLong();
    }

    /** Watches a marker file that does not exist, so the result does not depend on the machine running the test. */
    private Map<String, Object> enabled() {
        Map<String, Object> props = new HashMap<>();
        props.put("enabled", true);
        props.put("shutdownMarkerFile", missingShutdownMarkerFile());
        return props;
    }

    private Map<String, Object> enforced() {
        Map<String, Object> props = enabled();
        props.put("enforced", true);
        return props;
    }

    private Map<String, Object> watching(String shutdownMarkerFile) {
        Map<String, Object> props = enforced();
        props.put("shutdownMarkerFile", shutdownMarkerFile);
        return props;
    }

    private ShutdownSafety activate(Map<String, Object> props) {
        ShutdownSafety shutdownSafety = new ShutdownSafety();
        MockOsgi.injectServices(shutdownSafety, bundleContext);
        MockOsgi.activate(shutdownSafety, bundleContext, props);
        return shutdownSafety;
    }

    /** The mock registry binds and unbinds dynamic references only for components registered in it. */
    private ShutdownSafety activateInServiceRegistry(Map<String, Object> props) {
        ShutdownSafety shutdownSafety = activate(props);
        bundleContext.registerService(ShutdownSafety.class, shutdownSafety, null);
        return shutdownSafety;
    }

    private ServiceRegistration<TaggedHealthChecks> healthChecksAreAvailable() {
        return bundleContext.registerService(TaggedHealthChecks.class, taggedHealthChecks, null);
    }

    private void taggedHealthCheckIsCritical() {
        when(taggedHealthChecks.findCriticalIssues(any()))
                .thenReturn(Collections.singletonList(new HealthIssue(
                        HealthIssueSeverity.CRITICAL, HealthIssueCategory.INSTANCE, "Required paths check", null)));
        healthChecksAreAvailable();
    }

    private String missingShutdownMarkerFile() {
        return tempDir.resolve("missing-shutdown").toString();
    }

    private Path existingShutdownMarkerFile() throws Exception {
        return Files.createFile(tempDir.resolve("shutdown"));
    }

    /** Shutdown issues read from the "boot skipped" warning of a boot that gives up at once. */
    private List<String> shutdownIssues(ShutdownSafety shutdownSafety) {
        int logged = logs(Level.WARN).size();
        if (shutdownSafety.awaitBootAllowed(0, 0)) {
            return Collections.emptyList();
        }
        List<String> warnings = logs(Level.WARN);
        String skipped = warnings.get(warnings.size() - 1);
        assertEquals(logged + 1, warnings.size());
        assertTrue(skipped.startsWith(SKIPPED_PREFIX), skipped);
        String issues = skipped.substring(SKIPPED_PREFIX.length() + 1, skipped.length() - 1);
        return Arrays.asList(issues.split(", "));
    }

    private static LockInfo lockedFor(long millis) {
        Calendar lockedUntil = Calendar.getInstance();
        lockedUntil.setTimeInMillis(System.currentTimeMillis() + millis);
        return new LockInfo(Calendar.getInstance(), lockedUntil);
    }

    private long missingHealthCheckServiceLogs() {
        return logs(Level.INFO).stream()
                .filter(MISSING_HEALTH_CHECK_SERVICE::equals)
                .count();
    }

    private String lastLog(Level level) {
        List<String> logs = logs(level);
        return logs.isEmpty() ? null : logs.get(logs.size() - 1);
    }

    private List<String> logs(Level level) {
        return TestLoggerFactory.getTestLogger(ShutdownSafety.class).getLoggingEvents().stream()
                .filter(event -> event.getLevel() == level)
                .map(event -> MessageFormatter.arrayFormat(
                                event.getMessage(), event.getArguments().toArray())
                        .getMessage())
                .collect(Collectors.toList());
    }
}
