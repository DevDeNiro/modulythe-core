package com.modulythe.framework.reactive.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class ReactiveTechnicalRestClientTest {

    private final ExchangeFunction exchangeFunction = mock(ExchangeFunction.class);
    private final ReactiveTechnicalRestClient client =
            new ReactiveTechnicalRestClient(WebClient.builder().exchangeFunction(exchangeFunction));

    private void respond(ClientResponse response) {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.just(response));
    }

    private ClientRequest sentRequest() {
        ArgumentCaptor<ClientRequest> request = ArgumentCaptor.forClass(ClientRequest.class);
        verify(exchangeFunction).exchange(request.capture());
        return request.getValue();
    }

    @Test
    void sendsTheBearerTokenAndReturnsTheResponseEntity() {
        respond(ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE).body("created").build());

        StepVerifier.create(client.postData("http://localhost/api/orders", "my-token", "order", String.class))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
                    assertThat(response.getBody()).isEqualTo("created");
                })
                .verifyComplete();

        assertThat(sentRequest().method()).isEqualTo(HttpMethod.POST);
        assertThat(sentRequest().headers().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer my-token");
    }

    @Test
    void sendsNoAuthorizationHeaderWithoutToken() {
        respond(ClientResponse.create(HttpStatus.NO_CONTENT).build());

        StepVerifier.create(client.deleteData("http://localhost/api/orders/1", null, Void.class))
                .assertNext(response -> assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT))
                .verifyComplete();

        assertThat(sentRequest().method()).isEqualTo(HttpMethod.DELETE);
        assertThat(sentRequest().headers().containsHeader(HttpHeaders.AUTHORIZATION)).isFalse();
    }

    @Test
    void exchangesAnyMethodAndGenericResponseType() {
        respond(ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).body("[\"a\",\"b\"]").build());

        StepVerifier.create(client.exchange(HttpMethod.PATCH, "http://localhost/api/tags", " ", Map.of("tag", "a"),
                        new ParameterizedTypeReference<List<String>>() {
                        }))
                .assertNext(response -> assertThat(response.getBody()).containsExactly("a", "b"))
                .verifyComplete();

        assertThat(sentRequest().method()).isEqualTo(HttpMethod.PATCH);
        assertThat(sentRequest().headers().containsHeader(HttpHeaders.AUTHORIZATION)).isFalse();
    }

    @Test
    void logsErrorResponsesWithoutQueryStringAndPropagatesThem(CapturedOutput output) {
        respond(ClientResponse.create(HttpStatus.BAD_REQUEST).build());

        StepVerifier.create(client.getData("http://localhost/api/orders?token=secret", "my-token", String.class))
                .expectError(WebClientResponseException.BadRequest.class)
                .verify();

        assertThat(output).contains("REST call failed with status 400: GET http://localhost/api/orders")
                .doesNotContain("secret");
    }
}
