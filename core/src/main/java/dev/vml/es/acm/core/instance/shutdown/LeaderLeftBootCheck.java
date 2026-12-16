package dev.vml.es.acm.core.instance.shutdown;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import org.apache.sling.discovery.ClusterView;
import org.apache.sling.discovery.InstanceDescription;
import org.apache.sling.discovery.TopologyEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Decides if automatic scripts boot again after the leader left the cluster and may have cut running scripts. */
class LeaderLeftBootCheck {

    private static final Logger LOG = LoggerFactory.getLogger(LeaderLeftBootCheck.class);

    boolean shouldBoot(TopologyEvent event, BooleanSupplier localInstanceReady, boolean enforced) {
        if (event.getType() != TopologyEvent.Type.TOPOLOGY_CHANGED) {
            return false;
        }
        Set<String> leftInstances = findLeftInstances(event);
        if (leftInstances.isEmpty()) {
            return false;
        }
        String previousLeader = findPreviousLeader(event);
        if (!leftInstances.contains(previousLeader)) {
            LOG.info(
                    "Instances left the cluster: {}, previous leader: {} - previous leader stayed in the cluster,"
                            + " nothing to do",
                    leftInstances,
                    previousLeader);
            return false;
        }
        if (!event.getNewView().getLocalInstance().isLeader()) {
            LOG.info(
                    "Instances left the cluster: {}, previous leader: {} - local instance is not leader, nothing to do",
                    leftInstances,
                    previousLeader);
            return false;
        }
        if (!localInstanceReady.getAsBoolean()) {
            LOG.info(
                    "Instances left the cluster: {}, previous leader: {} - local instance is leader but not ready,"
                            + " nothing to do",
                    leftInstances,
                    previousLeader);
            return false;
        }
        if (!enforced) {
            LOG.info(
                    "Instances left the cluster: {}, previous leader: {} - local instance is leader, would boot"
                            + " automatic scripts (log only)",
                    leftInstances,
                    previousLeader);
            return false;
        }
        LOG.info(
                "Instances left the cluster: {}, previous leader: {} - local instance is leader, booting automatic"
                        + " scripts",
                leftInstances,
                previousLeader);
        return true;
    }

    private Set<String> findLeftInstances(TopologyEvent event) {
        Set<String> remaining = slingIds(event.getNewView().getLocalInstance().getClusterView());
        return slingIds(event.getOldView().getLocalInstance().getClusterView()).stream()
                .filter(slingId -> !remaining.contains(slingId))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private String findPreviousLeader(TopologyEvent event) {
        return event.getOldView()
                .getLocalInstance()
                .getClusterView()
                .getLeader()
                .getSlingId();
    }

    private Set<String> slingIds(ClusterView cluster) {
        return cluster.getInstances().stream()
                .map(InstanceDescription::getSlingId)
                .collect(Collectors.toSet());
    }
}
