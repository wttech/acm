package dev.vml.es.acm.core.instance.shutdown;

import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.sling.discovery.ClusterView;
import org.apache.sling.discovery.InstanceDescription;
import org.apache.sling.discovery.TopologyEvent;
import org.apache.sling.discovery.TopologyView;

/** Topology events built from mocked views, as Sling discovery sends them. */
final class TopologyEvents {

    static final String LOCAL_INSTANCE = "local-instance";

    static final String LEFT_INSTANCE = "left-instance";

    static final String JOINED_INSTANCE = "joined-instance";

    static final String NEW_LEADER_INSTANCE = "new-leader-instance";

    static final String STAYING_LEADER_INSTANCE = "staying-leader-instance";

    static final String OTHER_INSTANCE = "other-instance";

    private static final String OTHER_CLUSTER_INSTANCE = "other-cluster-instance";

    private TopologyEvents() {}

    static TopologyEvent leaderLeftLocalBecameLeader() {
        return instanceChanged(
                view(LOCAL_INSTANCE, false, LEFT_INSTANCE, LOCAL_INSTANCE), view(LOCAL_INSTANCE, true, LOCAL_INSTANCE));
    }

    static TopologyEvent instanceChanged(TopologyView viewBefore, TopologyView viewAfter) {
        return new TopologyEvent(TopologyEvent.Type.TOPOLOGY_CHANGED, viewBefore, viewAfter);
    }

    /**
     * Topology view with the given instances in the local cluster. The leader is the local instance, or else the first
     * other instance.
     */
    static TopologyView view(String localSlingId, boolean localIsLeader, String... clusterSlingIds) {
        ClusterView cluster = mock(ClusterView.class);
        List<InstanceDescription> instances = Arrays.stream(clusterSlingIds)
                .map(slingId -> instance(slingId, cluster))
                .collect(Collectors.toList());
        when(cluster.getInstances()).thenReturn(instances);
        InstanceDescription local = instance(localSlingId, cluster);
        when(local.isLeader()).thenReturn(localIsLeader);
        InstanceDescription leader = localIsLeader
                ? local
                : instances.stream()
                        .filter(instance -> !instance.getSlingId().equals(localSlingId))
                        .findFirst()
                        .orElse(null);
        when(cluster.getLeader()).thenReturn(leader);
        TopologyView view = mock(TopologyView.class);
        when(view.getLocalInstance()).thenReturn(local);
        when(view.getInstances()).thenReturn(new HashSet<>(instances));
        return view;
    }

    static TopologyView withOtherClusterInstance(TopologyView view) {
        Set<InstanceDescription> instances = new HashSet<>(view.getInstances());
        instances.add(instance(OTHER_CLUSTER_INSTANCE, mock(ClusterView.class)));
        when(view.getInstances()).thenReturn(instances);
        return view;
    }

    private static InstanceDescription instance(String slingId, ClusterView cluster) {
        InstanceDescription instance = mock(InstanceDescription.class);
        when(instance.getSlingId()).thenReturn(slingId);
        when(instance.getClusterView()).thenReturn(cluster);
        return instance;
    }
}
