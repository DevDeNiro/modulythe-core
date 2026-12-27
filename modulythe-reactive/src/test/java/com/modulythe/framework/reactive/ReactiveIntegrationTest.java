package com.modulythe.framework.reactive;

import com.modulythe.framework.application.security.AuthenticatedUser;
import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import com.modulythe.framework.reactive.autoconfigure.ReactiveErrorHandlingAutoConfiguration;
import com.modulythe.framework.reactive.autoconfigure.ReactiveRestClientAutoConfiguration;
import com.modulythe.framework.reactive.autoconfigure.ReactiveSecurityAutoConfiguration;
import com.modulythe.framework.reactive.exception.ReactiveApiExceptionHandler;
import com.modulythe.framework.reactive.rest.ReactiveTechnicalRestClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.reactive.config.EnableWebFlux;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.springSecurity;

class ReactiveIntegrationTest {

    @RestController
    public static class TestController {

        @GetMapping("/business/{category}")
        public Mono<String> business(@PathVariable ErrorCategory category) {
            return Mono.error(BusinessException.of(category, "ORDER_SHIPPED", "Order already shipped"));
        }

        @GetMapping("/missing")
        public Mono<String> missing() {
            return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown order"));
        }

        @GetMapping("/unexpected")
        public Mono<String> unexpected() {
            return Mono.error(new IllegalStateException("boom"));
        }

        @GetMapping("/secured")
        public Mono<String> secured() {
            return Mono.just("ok");
        }

        @GetMapping("/public/ping")
        public Mono<String> ping() {
            return Mono.just("pong");
        }

        @GetMapping("/me")
        public Mono<String> me(@AuthenticationPrincipal AuthenticatedUser user) {
            return Mono.just(user.uuid() + " " + user.roles());
        }

        @GetMapping("/admin")
        @PreAuthorize("hasRole('ADMIN') and hasAuthority('SCOPE_orders:read')")
        public Mono<String> admin() {
            return Mono.just("admin");
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebFlux
    @Import(TestController.class)
    static class WebConfiguration {
    }

    private final WebTestClient standaloneClient = WebTestClient.bindToController(new TestController())
            .controllerAdvice(new ReactiveApiExceptionHandler())
            .build();

    private static final Jwt ADMIN_TOKEN = Jwt.withTokenValue("admin-token").header("alg", "none")
            .subject("user-1").claim("roles", List.of("ADMIN")).claim("scope", "orders:read").build();

    private static final String BEARER = "Bearer " + ADMIN_TOKEN.getTokenValue();

    private final ReactiveWebApplicationContextRunner runner = new ReactiveWebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ReactiveErrorHandlingAutoConfiguration.class,
                    ReactiveSecurityAutoConfiguration.class, ReactiveRestClientAutoConfiguration.class))
            .withUserConfiguration(WebConfiguration.class)
            .withBean(ReactiveJwtDecoder.class, () -> token -> ADMIN_TOKEN.getTokenValue().equals(token)
                    ? Mono.just(ADMIN_TOKEN)
                    : Mono.error(new BadJwtException("Unknown token")));

    private static WebTestClient client(ApplicationContext context) {
        return WebTestClient.bindToApplicationContext(context).apply(springSecurity()).configureClient().build();
    }

    private static void expectProblem(WebTestClient.ResponseSpec response, int status) {
        response.expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody().jsonPath("$.status").isEqualTo(status);
    }

    @ParameterizedTest
    @CsvSource({"BUSINESS_RULE, 422", "VALIDATION, 400", "NOT_FOUND, 404", "CONFLICT, 409", "FORBIDDEN, 403"})
    void businessExceptionGetsTheStatusOfItsCategory(ErrorCategory category, int status) {
        standaloneClient.get().uri("/business/" + category).exchange()
                .expectStatus().isEqualTo(status)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail").isEqualTo("Order already shipped")
                .jsonPath("$.errors[0].code").isEqualTo("ORDER_SHIPPED");
    }

    @Test
    void webFluxErrorsKeepTheirStatus() {
        standaloneClient.get().uri("/missing").exchange().expectStatus().isNotFound();
        standaloneClient.post().uri("/secured").exchange().expectStatus().isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @Test
    void unexpectedExceptionsAreLeftToSpringBoot() {
        standaloneClient.get().uri("/unexpected").exchange().expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void startsWithoutDatabaseAndRegistersTheFrameworkBeans() {
        runner.run(context -> assertThat(context)
                .hasNotFailed()
                .hasSingleBean(ReactiveApiExceptionHandler.class)
                .hasSingleBean(UserMapper.class)
                .hasSingleBean(SecurityWebFilterChain.class));
    }

    @Test
    void securesEveryExchangeButThePublicPathsWithProblemDetails() {
        runner.withPropertyValues("modulythe.security.public-paths=/public/**").run(context -> {
            WebTestClient client = client(context);

            client.get().uri("/public/ping").exchange().expectStatus().isOk();
            WebTestClient.ResponseSpec anonymous = client.get().uri("/secured").exchange();
            anonymous.expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            expectProblem(anonymous, 401);
            expectProblem(client.get().uri("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer unknown").exchange(),
                    401);
            WebTestClient.ResponseSpec denied = client.mutateWith(mockJwt()).get().uri("/admin").exchange();
            denied.expectHeader().doesNotExist(HttpHeaders.WWW_AUTHENTICATE);
            expectProblem(denied, 403);
            client.mutateWith(mockJwt()).get().uri("/business/CONFLICT").exchange()
                    .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                    .expectBody().jsonPath("$.errors[0].code").isEqualTo("ORDER_SHIPPED");
        });
    }

    @Test
    void authenticatesTheTokenUserWithItsRolesAndScopes() {
        runner.run(context -> {
            WebTestClient client = client(context);

            client.get().uri("/me").header(HttpHeaders.AUTHORIZATION, BEARER).exchange()
                    .expectStatus().isOk()
                    .expectBody(String.class).isEqualTo("user-1 [ADMIN]");
            client.get().uri("/admin").header(HttpHeaders.AUTHORIZATION, BEARER).exchange().expectStatus().isOk();
        });
    }

    @Test
    void appliesTheCorsConfigurationOfTheApplication() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.addAllowedOrigin("https://app.example.com");
        cors.addAllowedMethod("GET");
        runner.withBean(UrlBasedCorsConfigurationSource.class, () -> {
            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration("/**", cors);
            return source;
        }).run(context -> client(context).options().uri("http://localhost/secured")
                .header(HttpHeaders.ORIGIN, "https://app.example.com")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.example.com"));
    }

    @Test
    void failsFastOnAnIncompleteOpaqueConfiguration() {
        runner.withPropertyValues("modulythe.security.mode=opaque").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("introspection-uri");
        });
    }

    @Test
    void restClientNeedsAWebClientBuilder() {
        runner.run(context -> assertThat(context).doesNotHaveBean(ReactiveTechnicalRestClient.class));
        runner.withBean(WebClient.Builder.class, WebClient::builder)
                .run(context -> assertThat(context).hasSingleBean(ReactiveTechnicalRestClient.class));
    }
}
