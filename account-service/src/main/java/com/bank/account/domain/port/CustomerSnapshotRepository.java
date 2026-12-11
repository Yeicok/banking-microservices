package com.bank.account.domain.port;

import com.bank.account.domain.model.CustomerSnapshot;
import java.util.Optional;

public interface CustomerSnapshotRepository {

    CustomerSnapshot save(CustomerSnapshot snapshot);

    Optional<CustomerSnapshot> findByClientId(String clientId);
}
