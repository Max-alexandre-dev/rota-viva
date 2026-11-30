package com.equipe404.rotaviva.support;

import com.equipe404.rotaviva.core.coordinators.repository.CoordinatorRepository;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@TestConfiguration(proxyBeanMethods = false)
public class AuthenticatedMockMvcConfig {

    @Bean
    TestCoordinators testCoordinators(CoordinatorRepository repository) {
        return new TestCoordinators(repository);
    }

    @Bean
    MockMvcBuilderCustomizer authenticatedRequests(TestCoordinators coordinators) {
        return builder -> builder.defaultRequest(get("/").with(request -> jwt()
                .jwt(token -> token.subject(String.valueOf(coordinators.authenticatedId())))
                .postProcessRequest(request)));
    }
}
