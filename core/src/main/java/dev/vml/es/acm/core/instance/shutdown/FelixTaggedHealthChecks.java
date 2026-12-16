package dev.vml.es.acm.core.instance.shutdown;

import dev.vml.es.acm.core.instance.HealthIssue;
import dev.vml.es.acm.core.instance.HealthIssueCategory;
import dev.vml.es.acm.core.instance.HealthIssueSeverity;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.apache.felix.hc.api.Result;
import org.apache.felix.hc.api.ResultLog;
import org.apache.felix.hc.api.execution.HealthCheckExecutionOptions;
import org.apache.felix.hc.api.execution.HealthCheckExecutionResult;
import org.apache.felix.hc.api.execution.HealthCheckExecutor;
import org.apache.felix.hc.api.execution.HealthCheckSelector;

/** Loaded only once a health check executor exists, so the Felix Health Check API stays optional (AEM 6.5). */
class FelixTaggedHealthChecks implements TaggedHealthChecks {

    private final HealthCheckExecutor executor;

    /** Takes an object, so callers do not load the Felix Health Check API. */
    FelixTaggedHealthChecks(Object executor) {
        this.executor = (HealthCheckExecutor) executor;
    }

    @Override
    public List<HealthIssue> findCriticalIssues(String[] tags) {
        HealthCheckExecutionOptions anyOfTags = new HealthCheckExecutionOptions().setCombineTagsWithOr(true);
        return executor.execute(HealthCheckSelector.tags(tags), anyOfTags).stream()
                .filter(result -> result.getHealthCheckResult().getStatus() == Result.Status.CRITICAL)
                .map(this::toIssue)
                .collect(Collectors.toList());
    }

    private HealthIssue toIssue(HealthCheckExecutionResult result) {
        return new HealthIssue(
                HealthIssueSeverity.CRITICAL,
                HealthIssueCategory.INSTANCE,
                "Health check critical: " + result.getHealthCheckMetadata().getName(),
                describe(result.getHealthCheckResult()));
    }

    /** Debug entries come first and would hide the reason. */
    private String describe(Result result) {
        return StreamSupport.stream(result.spliterator(), false)
                .filter(entry -> !entry.isDebug())
                .map(ResultLog.Entry::getMessage)
                .collect(Collectors.joining("; "));
    }
}
