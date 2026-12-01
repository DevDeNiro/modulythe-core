package com.modulythe.framework.reactive.rest;

import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * Calls REST APIs with the application's {@link WebClient}, optionally with a bearer token, e.g. to relay the token of
 * the current request. For machine-to-machine calls, prefer a {@code WebClient} configured with Spring Security's
 * OAuth2 client support.
 * <p>
 * Error responses are logged, with their status, method and URL without query string, then propagated as
 * {@link WebClientResponseException}.
 */
public class ReactiveTechnicalRestClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReactiveTechnicalRestClient.class);

    private final WebClient webClient;

    public ReactiveTechnicalRestClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public <T> Mono<ResponseEntity<T>> getData(String url, @Nullable String token, Class<T> responseType) {
        return exchange(HttpMethod.GET, url, token, null, ParameterizedTypeReference.forType(responseType));
    }

    public <T> Mono<ResponseEntity<T>> postData(String url, @Nullable String token, @Nullable Object body,
                                                Class<T> responseType) {
        return exchange(HttpMethod.POST, url, token, body, ParameterizedTypeReference.forType(responseType));
    }

    public <T> Mono<ResponseEntity<T>> putData(String url, @Nullable String token, @Nullable Object body,
                                               Class<T> responseType) {
        return exchange(HttpMethod.PUT, url, token, body, ParameterizedTypeReference.forType(responseType));
    }

    public <T> Mono<ResponseEntity<T>> deleteData(String url, @Nullable String token, Class<T> responseType) {
        return exchange(HttpMethod.DELETE, url, token, null, ParameterizedTypeReference.forType(responseType));
    }

    /**
     * Sends a request with any method and reads a response of any type, e.g.
     * {@code new ParameterizedTypeReference<List<OrderDto>>() {}}.
     *
     * @param token the bearer token, no {@code Authorization} header when blank or {@code null}
     * @param body  the request body, none when {@code null}
     */
    public <T> Mono<ResponseEntity<T>> exchange(HttpMethod method, String url, @Nullable String token,
                                                @Nullable Object body, ParameterizedTypeReference<T> responseType) {
        WebClient.RequestBodySpec request = webClient.method(method).uri(url).headers(headers -> {
            if (StringUtils.isNotBlank(token)) {
                headers.setBearerAuth(token);
            }
        });
        WebClient.RequestHeadersSpec<?> spec = Objects.isNull(body) ? request : request.bodyValue(body);
        return spec.retrieve()
                .toEntity(responseType)
                .doOnError(WebClientResponseException.class, e -> LOGGER.warn("REST call failed with status {}: {} {}",
                        e.getStatusCode().value(), method, StringUtils.substringBefore(url, '?')));
    }
}
