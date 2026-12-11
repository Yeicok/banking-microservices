package com.bank.account.application;

import com.bank.account.application.event.CustomerEvent;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(CustomerSnapshotService.class);

    private final CustomerSnapshotRepository snapshots;
    private final AccountRepository accounts;

    public CustomerSnapshotService(CustomerSnapshotRepository snapshots, AccountRepository accounts) {
        this.snapshots = snapshots;
        this.accounts = accounts;
    }

    public void handle(CustomerEvent event) {
        String type = event.type();
        if (!"CREATED".equals(type) && !"UPDATED".equals(type) && !"DELETED".equals(type)) {
            log.warn("Ignoring customer event with unknown type '{}' for clientId {}", type, event.clientId());
            return;
        }
        boolean stale = snapshots.findByClientId(event.clientId())
                .map(existing -> existing.updatedAt().isAfter(event.occurredAt()))
                .orElse(false);
        if (stale) {
            log.info("Ignoring stale {} event for clientId {}", type, event.clientId());
            return;
        }
        boolean deleted = "DELETED".equals(type);
        snapshots.save(new CustomerSnapshot(event.clientId(), event.name(),
                !deleted && event.active(), event.occurredAt()));
        if (deleted) {
            accounts.deactivateAllByClientId(event.clientId());
        }
    }
}
