package io.github.k8s.watcher.core.leader;

import io.fabric8.kubernetes.api.model.coordination.v1.Lease;
import io.fabric8.kubernetes.api.model.coordination.v1.LeaseBuilder;
import io.fabric8.kubernetes.api.model.coordination.v1.LeaseSpec;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
public class LeaderElection implements AutoCloseable {
    
    private final KubernetesClient client;
    
    private final String namespace;
    
    private final String name;
    
    private final Duration leaseDuration;
    
    private final Duration renewDeadline;
    
    private final Duration retryPeriod;
    
    private final LeaderElectionListener listener;
    
    private final String holderIdentity;
    
    private final ScheduledExecutorService scheduler;
    
    private final AtomicBoolean running = new AtomicBoolean(false);
    
    private final AtomicBoolean isLeader = new AtomicBoolean(false);
    
    private Future<?> renewTask;
    
    public LeaderElection(KubernetesClient client, String namespace, String name,
                         Duration leaseDuration, Duration renewDeadline, Duration retryPeriod,
                         LeaderElectionListener listener) {
        this.client = Objects.requireNonNull(client, "client cannot be null");
        this.namespace = Objects.requireNonNull(namespace, "namespace cannot be null");
        this.name = Objects.requireNonNull(name, "name cannot be null");
        this.leaseDuration = Objects.requireNonNull(leaseDuration, "leaseDuration cannot be null");
        this.renewDeadline = Objects.requireNonNull(renewDeadline, "renewDeadline cannot be null");
        this.retryPeriod = Objects.requireNonNull(retryPeriod, "retryPeriod cannot be null");
        this.listener = Objects.requireNonNull(listener, "listener cannot be null");
        this.holderIdentity = generateHolderIdentity();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "leader-election-" + name);
            t.setDaemon(true);
            return t;
        });
    }
    
    private String generateHolderIdentity() {
        String hostname = System.getenv().getOrDefault("HOSTNAME", "unknown");
        String uid = UUID.randomUUID().toString().substring(0, 8);
        return hostname + "-" + uid;
    }
    
    public void start() {
        if (running.compareAndSet(false, true)) {
            log.info("Starting leader election for {}/{} with identity {}", namespace, name, holderIdentity);
            
            try {
                createLeaseIfNotExists();
                
                acquireLeadership();
                
                log.info("Leader election started for {}/{}", namespace, name);
            } catch (Exception e) {
                log.error("Failed to start leader election", e);
                running.set(false);
                throw e;
            }
        }
    }
    
    private void createLeaseIfNotExists() {
        try {
            Lease existingLease = client.resources(Lease.class)
                .inNamespace(namespace)
                .withName(name)
                .get();
            
            if (existingLease == null) {
                Lease newLease = new LeaseBuilder()
                    .withNewMetadata()
                    .withName(name)
                    .withNamespace(namespace)
                    .endMetadata()
                    .withNewSpec()
                    .withLeaseDurationSeconds((int) leaseDuration.getSeconds())
                    .endSpec()
                    .build();
                
                client.resources(Lease.class)
                    .inNamespace(namespace)
                    .create(newLease);
                
                log.info("Created lease {}/{}", namespace, name);
            }
        } catch (KubernetesClientException e) {
            if (e.getCode() != 409) {
                throw e;
            }
        }
    }
    
    private void acquireLeadership() {
        renewTask = scheduler.scheduleAtFixedRate(() -> {
            if (!running.get()) {
                return;
            }
            
            try {
                renewOrAcquire();
            } catch (Exception e) {
                log.error("Error during leader election", e);
            }
        }, 0, retryPeriod.toMillis(), TimeUnit.MILLISECONDS);
    }
    
    private void renewOrAcquire() {
        try {
            Lease lease = client.resources(Lease.class)
                .inNamespace(namespace)
                .withName(name)
                .get();
            
            if (lease == null) {
                log.warn("Lease {}/{} not found, attempting to create", namespace, name);
                createLeaseIfNotExists();
                return;
            }
            
            LeaseSpec spec = lease.getSpec();
            String currentHolder = spec != null ? spec.getHolderIdentity() : null;
            
            if (holderIdentity.equals(currentHolder)) {
                renewLease(lease);
            } else if (isLeaseExpired(spec)) {
                acquireLease(lease);
            } else {
                if (isLeader.compareAndSet(true, false)) {
                    log.info("Lost leadership to {}", currentHolder);
                    listener.onLostLeadership();
                }
            }
        } catch (KubernetesClientException e) {
            log.error("Kubernetes API error during leader election", e);
        }
    }
    
    private boolean isLeaseExpired(LeaseSpec spec) {
        if (spec == null || spec.getRenewTime() == null) {
            return true;
        }
        
        try {
            OffsetDateTime renewTime = OffsetDateTime.parse(spec.getRenewTime());
            long currentTime = System.currentTimeMillis() / 1000;
            long leaseDurationSecs = spec.getLeaseDurationSeconds() != null 
                ? spec.getLeaseDurationSeconds() 
                : (int) leaseDuration.getSeconds();
            
            return (currentTime - renewTime.toEpochSecond()) > leaseDurationSecs;
        } catch (Exception e) {
            log.error("Error parsing lease time: {}", e.getMessage(), e);
            return true;
        }
    }
    
    private void renewLease(Lease lease) {
        try {
            Lease updatedLease = new LeaseBuilder(lease)
                .editSpec()
                .withRenewTime(OffsetDateTime.now().toString())
                .endSpec()
                .build();
            
            client.resources(Lease.class)
                .inNamespace(namespace)
                .withName(name)
                .replace(updatedLease);
            
            if (isLeader.compareAndSet(false, true)) {
                log.info("Gained leadership for {}/{}", namespace, name);
                listener.onGainedLeadership();
            }
        } catch (KubernetesClientException e) {
            if (e.getCode() == 409) {
                log.warn("Conflict when renewing lease, will retry");
            } else {
                throw e;
            }
        }
    }
    
    private void acquireLease(Lease lease) {
        try {
            Lease updatedLease = new LeaseBuilder(lease)
                .editSpec()
                .withHolderIdentity(holderIdentity)
                .withLeaseDurationSeconds((int) leaseDuration.getSeconds())
                .withAcquireTime(OffsetDateTime.now().toString())
                .withRenewTime(OffsetDateTime.now().toString())
                .endSpec()
                .build();
            
            client.resources(Lease.class)
                .inNamespace(namespace)
                .withName(name)
                .replace(updatedLease);
            
            if (isLeader.compareAndSet(false, true)) {
                log.info("Gained leadership for {}/{}", namespace, name);
                listener.onGainedLeadership();
            }
        } catch (KubernetesClientException e) {
            if (e.getCode() == 409) {
                log.debug("Conflict when acquiring lease, another instance became leader");
            } else {
                throw e;
            }
        }
    }
    
    public boolean isLeader() {
        return isLeader.get();
    }
    
    public String getHolderIdentity() {
        return holderIdentity;
    }
    
    @Override
    public void close() {
        if (running.compareAndSet(true, false)) {
            log.info("Stopping leader election for {}/{}", namespace, name);
            
            if (renewTask != null) {
                renewTask.cancel(false);
            }
            
            if (isLeader.get()) {
                try {
                    releaseLeadership();
                } catch (Exception e) {
                    log.error("Error releasing leadership", e);
                }
            }
            
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
            
            log.info("Leader election stopped for {}/{}", namespace, name);
        }
    }
    
    private void releaseLeadership() {
        try {
            Lease lease = OperationSupport
                .resource(client, Lease.class)
                .inNamespace(namespace)
                .withName(name)
                .get();
            
            if (lease != null && holderIdentity.equals(
                lease.getSpec() != null ? lease.getSpec().getHolderIdentity() : null)) {
                Lease updatedLease = new LeaseBuilder(lease)
                    .editSpec()
                    .withHolderIdentity(null)
                    .endSpec()
                    .build();
                
                OperationSupport
                    .resource(client, Lease.class)
                    .inNamespace(namespace)
                    .withName(name)
                    .replace(updatedLease);
                
                log.info("Released leadership for {}/{}", namespace, name);
            }
        } catch (Exception e) {
            log.error("Error releasing leadership", e);
        }
    }
}