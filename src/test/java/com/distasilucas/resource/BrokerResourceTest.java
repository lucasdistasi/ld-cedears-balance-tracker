package com.distasilucas.resource;

import com.distasilucas.model.Broker;
import com.distasilucas.model.BrokerManagement;
import com.distasilucas.model.response.BrokerResponse;
import com.distasilucas.service.BrokerService;
import com.distasilucas.service.TestUtils;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.distasilucas.service.TestUtils.BROKER_ID;
import static com.distasilucas.service.TestUtils.brokerRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrokerResourceTest {

    @Mock
    private BrokerService brokerService;

    private BrokerResource brokerResource;

    private static final String BROKER_ID_STRING = TestUtils.BROKER_ID.toString();

    @BeforeEach
    void setUp() {
        brokerResource = new BrokerResource(brokerService);
    }

    @Test
    void shouldReturnOkWithBrokerByIdUsingOneServiceCall() {
        var management = management(true);
        var expectedResponse = new BrokerResponse(BROKER_ID, "BALANZ", true, true);

        when(brokerService.findByIdForManagement(BROKER_ID)).thenReturn(management);

        try (Response response = brokerResource.findById(BROKER_ID_STRING)) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).findByIdForManagement(BROKER_ID);
        verifyNoMoreInteractions(brokerService);
    }

    @Test
    void shouldReturnOkWithAllBrokersUsingOneServiceCall() {
        var expectedResponse = List.of(new BrokerResponse(BROKER_ID, "BALANZ", true, true));

        when(brokerService.findAllForManagement()).thenReturn(List.of(management(true)));

        try (Response response = brokerResource.findAll()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).findAllForManagement();
        verifyNoMoreInteractions(brokerService);
    }

    @Test
    void shouldReturnNoContentWithEmptyBrokerList() {
        when(brokerService.findAllForManagement()).thenReturn(List.of());

        try (Response response = brokerResource.findAll()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
            assertFalse(response.hasEntity());
        }

        verify(brokerService).findAllForManagement();
        verifyNoMoreInteractions(brokerService);
    }

    @Test
    void shouldReturnCreatedWithSavedBrokerUsingOneServiceCall() {
        var request = brokerRequest();
        var expectedResponse = new BrokerResponse(BROKER_ID, "BALANZ", true, true);

        when(brokerService.save(request.name())).thenReturn(management(true));

        try (var response = brokerResource.save(request)) {
            assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).save(request.name());
        verifyNoMoreInteractions(brokerService);
    }

    @Test
    void shouldReturnOkWithUpdatedBrokerUsingOneServiceCall() {
        var request = brokerRequest();
        var expectedResponse = new BrokerResponse(BROKER_ID, "BALANZ", false, false);

        when(brokerService.update(BROKER_ID, request.name())).thenReturn(management(false));

        try (var response = brokerResource.update(BROKER_ID_STRING, request)) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).update(BROKER_ID, request.name());
        verifyNoMoreInteractions(brokerService);
    }

    @Test
    void shouldReturnNoContentWhenDeletingBroker() {
        try (var response = brokerResource.delete(BROKER_ID_STRING)) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
            assertFalse(response.hasEntity());
        }

        verify(brokerService).deleteById(BROKER_ID);
        verifyNoMoreInteractions(brokerService);
    }

    private static BrokerManagement management(boolean canManage) {
        return new BrokerManagement(
                new Broker(BROKER_ID, "Balanz"),
                canManage,
                canManage
        );
    }
}
