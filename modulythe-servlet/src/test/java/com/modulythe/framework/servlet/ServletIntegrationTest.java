package com.modulythe.framework.servlet;

import com.modulythe.framework.application.security.AuthenticatedUser;
import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import com.modulythe.framework.servlet.autoconfigure.ServletErrorHandlingAutoConfiguration;
import com.modulythe.framework.servlet.autoconfigure.ServletSecurityAutoConfiguration;
import com.modulythe.framework.servlet.exception.ServletApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ServletIntegrationTest {

    @RestController
    public static class TestController {

        @GetMapping("/business/{category}")
        public String business(@PathVariable ErrorCategory category) {
            throw BusinessException.of(category, "ORDER_SHIPPED", "Order already shipped");
        }

        @GetMapping("/missing")
        public String missing() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown order");
        }

        @GetMapping("/page")
        public String page(@RequestParam int number) {
            return "page " + number;
        }

        @GetMapping("/unexpected")
        public String unexpected() {
            throw new IllegalStateException("boom");
        }

        @GetMapping("/secured")
        public String secured() {
            return "ok";
        }

        @GetMapping("/public/ping")
        public String ping() {
            return "pong";
        }

        @GetMapping("/me")
        public String me(@AuthenticationPrincipal AuthenticatedUser user) {
            return user.uuid() + " " + user.roles();
        }

        @GetMapping("/admin")
        @PreAuthorize("hasRole('ADMIN') and hasAuthority('SCOPE_orders:read')")
        public String admin() {
            return "admin";
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import(TestController.class)
    static class WebConfiguration {
    }

    @Configuration(proxyBeanMethods = false)
    static class ApplicationBeans {

        @Bean
        SecurityFilterChain applicationFilterChain() {
            return new DefaultSecurityFilterChain(AnyRequestMatcher.INSTANCE);
        }

        @Bean
        ResponseEntityExceptionHandler applicationExceptionHandler() {
            return new ResponseEntityExceptionHandler() {
            };
        }

        @Bean
        UserMapper applicationUserMapper() {
            return new UserMapper();
        }
    }

    private final MockMvc standaloneMvc = MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new ServletApiExceptionHandler())
            .build();

    private static final Jwt ADMIN_TOKEN = Jwt.withTokenValue("admin-token").header("alg", "none")
            .subject("user-1").claim("roles", List.of("ADMIN")).claim("scope", "orders:read").build();

    private static final String BEARER = "Bearer " + ADMIN_TOKEN.getTokenValue();

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ServletErrorHandlingAutoConfiguration.class, ServletSecurityAutoConfiguration.class))
            .withUserConfiguration(WebConfiguration.class)
            .withBean(JwtDecoder.class, () -> token -> {
                if (ADMIN_TOKEN.getTokenValue().equals(token)) {
                    return ADMIN_TOKEN;
                }
                throw new BadJwtException("Unknown token");
            });

    private static MockMvc mvc(WebApplicationContext context) {
        return MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static ResultMatcher problem(int status) {
        return result -> {
            status().is(status).match(result);
            content().contentType(MediaType.APPLICATION_PROBLEM_JSON).match(result);
            jsonPath("$.status").value(status).match(result);
        };
    }

    @ParameterizedTest
    @CsvSource({"BUSINESS_RULE, 422", "VALIDATION, 400", "NOT_FOUND, 404", "CONFLICT, 409", "FORBIDDEN, 403"})
    void businessExceptionGetsTheStatusOfItsCategory(ErrorCategory category, int status) throws Exception {
        standaloneMvc.perform(get("/business/" + category))
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Order already shipped"))
                .andExpect(jsonPath("$.errors[0].code").value("ORDER_SHIPPED"));
    }

    @Test
    void springMvcErrorsKeepTheirStatus() throws Exception {
        standaloneMvc.perform(get("/missing")).andExpect(status().isNotFound());
        standaloneMvc.perform(get("/page")).andExpect(status().isBadRequest());
        standaloneMvc.perform(post("/page")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void unexpectedExceptionsAreLeftToSpringBoot() {
        assertThatThrownBy(() -> standaloneMvc.perform(get("/unexpected")))
                .hasRootCauseInstanceOf(IllegalStateException.class);
    }

    @Test
    void startsWithoutDatabaseAndRegistersTheFrameworkBeans() {
        runner.run(context -> assertThat(context)
                .hasNotFailed()
                .hasSingleBean(ServletApiExceptionHandler.class)
                .hasSingleBean(UserMapper.class)
                .hasSingleBean(SecurityFilterChain.class));
    }

    @Test
    void securesEveryRequestButThePublicPathsWithProblemDetails() {
        runner.withPropertyValues("modulythe.security.public-paths=/public/**").run(context -> {
            MockMvc mvc = mvc(context);

            mvc.perform(get("/public/ping")).andExpect(status().isOk());
            mvc.perform(get("/secured"))
                    .andExpect(problem(401))
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
            mvc.perform(get("/secured").header(HttpHeaders.AUTHORIZATION, "Bearer unknown")).andExpect(problem(401));
            mvc.perform(get("/admin").with(jwt()))
                    .andExpect(problem(403))
                    .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE));
            mvc.perform(get("/business/CONFLICT").with(jwt()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errors[0].code").value("ORDER_SHIPPED"));
        });
    }

    @Test
    void authenticatesTheTokenUserWithItsRolesAndScopes() {
        runner.run(context -> {
            MockMvc mvc = mvc(context);

            mvc.perform(get("/me").header(HttpHeaders.AUTHORIZATION, BEARER))
                    .andExpect(status().isOk())
                    .andExpect(content().string("user-1 [ADMIN]"));
            mvc.perform(get("/admin").header(HttpHeaders.AUTHORIZATION, BEARER)).andExpect(status().isOk());
        });
    }

    @Test
    void appliesTheCorsConfigurationOfTheApplication() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.addAllowedOrigin("https://app.example.com");
        cors.addAllowedMethod("GET");
        runner.withBean("corsConfigurationSource", UrlBasedCorsConfigurationSource.class, () -> {
            UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
            source.registerCorsConfiguration("/**", cors);
            return source;
        }).run(context -> mvc(context).perform(options("/secured")
                        .header(HttpHeaders.ORIGIN, "https://app.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.example.com")));
    }

    @Test
    void opaqueModeIsSupported() {
        runner.withPropertyValues("modulythe.security.mode=opaque",
                        "modulythe.security.introspection-uri=https://idp.example.com/introspect",
                        "modulythe.security.client-id=api", "modulythe.security.client-secret=secret")
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(SecurityFilterChain.class));
    }

    @Test
    void failsFastOnAnIncompleteOpaqueConfiguration() {
        runner.withPropertyValues("modulythe.security.mode=opaque").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("introspection-uri");
        });
    }

    @Test
    void backsOffWhenTheApplicationDefinesItsOwnBeans() {
        runner.withUserConfiguration(ApplicationBeans.class).run(context -> {
            assertThat(context).doesNotHaveBean(ServletApiExceptionHandler.class);
            assertThat(context.getBeanNamesForType(SecurityFilterChain.class)).containsExactly("applicationFilterChain");
            assertThat(context.getBeanNamesForType(UserMapper.class)).containsExactly("applicationUserMapper");
        });
    }
}
