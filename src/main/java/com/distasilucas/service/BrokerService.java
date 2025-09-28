package com.distasilucas.service;

import com.distasilucas.entity.BrokerEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.BrokerRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

import static com.distasilucas.constants.Constants.BROKER_NOT_FOUND;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class BrokerService {

    private final BrokerRepository brokerRepository;

    public BrokerEntity findById(UUID id) {
        log.info("Retrieving broker by id {}", id);

        return brokerRepository.findOptionalById(id)
                .orElseThrow(() -> {
                    var message = String.format(BROKER_NOT_FOUND, id);
                    return new ApiException(message, Response.Status.NOT_FOUND);
                });
    }

    public List<BrokerEntity> findAll() {
        log.info("Retrieving all brokers");

        return brokerRepository.findAllBrokers();
    }
}
