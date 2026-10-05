package com.modulythe.framework.infrastructure.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

class ReactiveGlobalExceptionHandlerTest {

    @RestController
    static class FailingController {

        @GetMapping("/missing-resource")
        Mono<String> missingResource() {
            // Same family as NoResourceFoundException (missing static file, e.g. a PWA icon)
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No static resource images/icons/icon-192x192.png."));
        }

        @GetMapping("/forbidden")
        Mono<String> forbidden() {
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "No organization context"));
        }

        @GetMapping("/unexpected")
        Mono<String> unexpected() {
            return Mono.error(new IllegalStateException("boom"));
        }
    }

    private final WebTestClient client = WebTestClient
            .bindToController(new FailingController())
            .controllerAdvice(new ReactiveGlobalExceptionHandler(null))
            .build();

    @Test
    void responseStatusExceptionKeepsItsNotFoundStatusInsteadOfBecomingA500() {
        client.get().uri("/missing-resource")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void responseStatusExceptionKeepsItsForbiddenStatus() {
        client.get().uri("/forbidden")
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void unexpectedExceptionIsStillMappedToA500() {
        client.get().uri("/unexpected")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
