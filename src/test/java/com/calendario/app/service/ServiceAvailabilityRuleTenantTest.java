package com.calendario.app.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.calendario.app.model.request.ServiceAvailabilityRuleRequest;
import com.calendario.persistence.service.ServiceAvailabilityRuleRepository;
import com.calendario.persistence.service.ServiceRepository;

import io.quarkus.test.InjectMock;
import io.quarkus.test.component.QuarkusComponentTest;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;
import org.junit.jupiter.api.Test;

@QuarkusComponentTest
class ServiceAvailabilityRuleTenantTest {
    @Inject
    ServiceAvailabilityRuleManager manager;

    @InjectMock
    ServiceRepository services;

    @InjectMock
    ServiceAvailabilityRuleRepository rules;

    @Test
    void rejectsAccessToAnotherTenantsRules() {
        when(services.getServiceById("other", 1L)).thenReturn(Optional.empty());
        ServiceAvailabilityRuleRequest request = new ServiceAvailabilityRuleRequest();

        assertThrows(NotFoundException.class, () -> manager.findByServiceId("other", 1L));
        assertThrows(NotFoundException.class, () -> manager.create("other", 1L, request));
        assertThrows(NotFoundException.class, () -> manager.update("other", 1L, 2L, request));
        assertThrows(NotFoundException.class, () -> manager.delete("other", 1L, 2L));

        verify(rules, never()).findByServiceId(1L);
        verify(rules, never()).create(any(), any());
        verify(rules, never()).update(any(), any(), any());
        verify(rules, never()).delete(any(), any());
    }
}
