package com.equipe404.rotaviva.support;

import com.equipe404.rotaviva.core.coordinators.entity.Coordinator;
import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;

public class TestCoordinators {

    public static final String EMAIL = "autenticado@teste.rotaviva.local";

    private final CoordinatorRepository repository;

    public TestCoordinators(CoordinatorRepository repository) {
        this.repository = repository;
    }

    public Long authenticatedId() {
        return repository.findByEmail(EMAIL)
                .orElseGet(() -> repository.saveAndFlush(
                        Coordinator.builder().name("Coordenador de teste").email(EMAIL).build()))
                .getId();
    }
}
