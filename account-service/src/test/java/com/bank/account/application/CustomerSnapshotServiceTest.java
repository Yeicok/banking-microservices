package com.bank.account.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.account.application.event.CustomerEvent;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerSnapshotServiceTest {

    private static final Instant T1000 = Instant.parse("2026-12-11T10:00:00Z");
    private static final Instant T1005 = Instant.parse("2026-12-11T10:05:00Z");

    @Mock CustomerSnapshotRepository snapshots;
    @Mock AccountRepository accounts;

    CustomerSnapshotService service;

    @BeforeEach
    void setUp() {
        service = new CustomerSnapshotService(snapshots, accounts);
    }

    private CustomerEvent event(String type, boolean active, Instant at) {
        return new CustomerEvent(type, 1L, "jlema", "Jose Lema", active, at);
    }

    @Test
    void created_savesSnapshot() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.empty());

        service.handle(event("CREATED", true, T1000));

        ArgumentCaptor<CustomerSnapshot> captor = ArgumentCaptor.forClass(CustomerSnapshot.class);
        verify(snapshots).save(captor.capture());
        assertThat(captor.getValue()).isEqualTo(new CustomerSnapshot("jlema", "Jose Lema", true, T1000));
    }

    @Test
    void sameEventTwice_isIdempotent() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.empty());
        service.handle(event("CREATED", true, T1000));
        ArgumentCaptor<CustomerSnapshot> captor = ArgumentCaptor.forClass(CustomerSnapshot.class);
        verify(snapshots).save(captor.capture());
        CustomerSnapshot first = captor.getValue();

        when(snapshots.findByClientId("jlema")).thenReturn(Optional.of(first));
        assertThatCode(() -> service.handle(event("CREATED", true, T1000))).doesNotThrowAnyException();

        ArgumentCaptor<CustomerSnapshot> all = ArgumentCaptor.forClass(CustomerSnapshot.class);
        verify(snapshots, org.mockito.Mockito.times(2)).save(all.capture());
        assertThat(all.getAllValues().get(1)).isEqualTo(first);
    }

    @Test
    void olderEvent_isIgnored() {
        when(snapshots.findByClientId("jlema"))
                .thenReturn(Optional.of(new CustomerSnapshot("jlema", "Jose Lema", true, T1005)));

        service.handle(event("DELETED", false, T1000));

        verify(snapshots, never()).save(any());
        verify(accounts, never()).deactivateAllByClientId(any());
    }

    @Test
    void deleted_marksInactiveAndDeactivatesAccounts() {
        when(snapshots.findByClientId("jlema"))
                .thenReturn(Optional.of(new CustomerSnapshot("jlema", "Jose Lema", true, T1000)));

        service.handle(event("DELETED", false, T1005));

        verify(accounts).deactivateAllByClientId("jlema");
        ArgumentCaptor<CustomerSnapshot> captor = ArgumentCaptor.forClass(CustomerSnapshot.class);
        verify(snapshots).save(captor.capture());
        assertThat(captor.getValue().active()).isFalse();
    }

    @Test
    void deletedForUnknownClient_doesNotThrow() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.empty());

        assertThatCode(() -> service.handle(event("DELETED", false, T1000))).doesNotThrowAnyException();

        verify(accounts).deactivateAllByClientId("jlema");
    }

    @Test
    void unknownType_isIgnored() {
        service.handle(event("WHATEVER", true, T1000));

        verify(snapshots, never()).save(any());
        verify(accounts, never()).deactivateAllByClientId(any());
    }
}
