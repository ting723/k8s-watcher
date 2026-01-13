package io.github.k8s.watcher.core.leader;

@FunctionalInterface
public interface LeaderElectionListener {
    
    void onGainedLeadership();
    
    default void onLostLeadership() {
    }
}