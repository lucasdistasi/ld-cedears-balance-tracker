package com.distasilucas.resource;

import com.distasilucas.entity.BrokerEntity;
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
import static com.distasilucas.service.TestUtils.brokerEntity;
import static com.distasilucas.service.TestUtils.brokerRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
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
    void shouldReturnOkWithBrokerById() {
        var expectedBroker = brokerEntity();
        var expectedResponse = expectedBroker.toResponse();

        when(brokerService.findById(BROKER_ID)).thenReturn(expectedBroker);

        try (Response response = brokerResource.findById(BROKER_ID_STRING)) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).findById(BROKER_ID);
    }

    @Test
    void shouldReturnOkWithAllBrokers() {
        var expectedBrokers = List.of(brokerEntity());
        var expectedResponse = expectedBrokers.stream()
                .map(BrokerEntity::toResponse)
                .toList();

        when(brokerService.findAll()).thenReturn(expectedBrokers);

        try (Response response = brokerResource.findAll()) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).findAll();
    }

    @Test
    void shouldReturnNoContentWithEmptyBrokerList() {
        when(brokerService.findAll()).thenReturn(List.of());

        try (Response response = brokerResource.findAll()) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
            assertFalse(response.hasEntity());
        }

        verify(brokerService).findAll();
    }

    @Test
    void shouldReturnCreatedWithSavedBroker() {
        var request = brokerRequest();
        var expectedBroker = brokerEntity();
        var expectedResponse = expectedBroker.toResponse();

        when(brokerService.save(request)).thenReturn(expectedBroker);

        try (var response = brokerResource.save(request)) {
            assertEquals(Response.Status.CREATED.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).save(request);
    }

    @Test
    void shouldReturnOkWithUpdatedBroker() {
        var request = brokerRequest();
        var expectedBroker = brokerEntity();
        var expectedResponse = expectedBroker.toResponse();

        when(brokerService.update(BROKER_ID, request)).thenReturn(expectedBroker);

        try (var response = brokerResource.update(BROKER_ID_STRING, request)) {
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus());
            assertEquals(expectedResponse, response.getEntity());
        }

        verify(brokerService).update(BROKER_ID, request);
    }

    @Test
    void shouldReturnNoContentWhenDeletingBroker() {
        try (var response = brokerResource.delete(BROKER_ID_STRING)) {
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), response.getStatus());
            assertFalse(response.hasEntity());
        }

        verify(brokerService).deleteById(BROKER_ID);
    }
}