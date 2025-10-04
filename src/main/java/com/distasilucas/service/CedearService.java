package com.distasilucas.service;

import com.distasilucas.entity.CedearEntity;
import com.distasilucas.exception.ApiException;
import com.distasilucas.repository.CedearRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

@Slf4j
@ApplicationScoped
@RequiredArgsConstructor(onConstructor_ = {@Inject})
public class CedearService {

    private final CedearRepository cedearRepository;

    public CedearEntity findById(UUID id) {
        log.info("Retrieving cedear by id {}", id);

        return cedearRepository.findOptionalById(id)
                .orElseThrow(() -> {
                    var message = String.format("Cedear with id [%s] not found", id);
                    return new ApiException(message, Response.Status.NOT_FOUND);
                });
    }

    public List<CedearEntity> findAll() {
        log.info("Retrieving all cedears");

        return cedearRepository.findAllList();
    }
}
