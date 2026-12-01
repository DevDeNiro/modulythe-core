package com.modulythe.framework.infrastructure;

import com.modulythe.framework.application.security.AuthenticatedUser;
import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.domain.common.pagination.PageableModel;
import com.modulythe.framework.domain.common.pagination.SortModel;
import com.modulythe.framework.domain.exception.BusinessError;
import com.modulythe.framework.domain.exception.BusinessException;
import com.modulythe.framework.domain.exception.ErrorCategory;
import com.modulythe.framework.infrastructure.common.pagination.PageableMapper;
import com.modulythe.framework.infrastructure.exception.ProblemDetails;
import com.modulythe.framework.infrastructure.security.AuthenticatedUserAuthentication;
import com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties;
import com.modulythe.framework.infrastructure.security.SecurityProblem;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.Map;

import static com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties.Mode.JWT;
import static com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties.Mode.OPAQUE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class InfrastructureTest {

    @ParameterizedTest
    @CsvSource({"BUSINESS_RULE, 422", "VALIDATION, 400", "NOT_FOUND, 404", "CONFLICT, 409", "FORBIDDEN, 403"})
    void eachErrorCategoryHasItsStatus(ErrorCategory category, int status) {
        assertThat(ProblemDetails.statusOf(category).value()).isEqualTo(status);
    }

    @Test
    void problemDetailCarriesTheMessageAndTheBusinessErrors() {
        BusinessException exception = new BusinessException(ErrorCategory.VALIDATION, List.of(
                new BusinessError("NAME_REQUIRED", "Name is required"),
                new BusinessError("EMAIL_INVALID", "Email is invalid")));

        ProblemDetail problem = ProblemDetails.of(exception);

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Name is required, Email is invalid");
        assertThat(problem.getProperties()).containsEntry("errors", exception.getBusinessErrors());
    }

    private static ModulytheSecurityProperties properties(ModulytheSecurityProperties.Mode mode,
                                                          @Nullable String clientSecret, List<String> roleClaims) {
        return new ModulytheSecurityProperties(mode, "https://idp/introspect", "client", clientSecret,
                List.of("/public/**"), roleClaims);
    }

    @Test
    void jwtModeNeedsNoIntrospectionSettings() {
        assertThat(properties(JWT, null, List.of()).mode()).isEqualTo(JWT);
    }

    @Test
    void opaqueModeRequiresEveryIntrospectionSetting() {
        assertThat(properties(OPAQUE, "secret", List.of()).mode()).isEqualTo(OPAQUE);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> properties(OPAQUE, " ", List.of()))
                .withMessageContaining("introspection-uri");
    }

    @Test
    void roleClaimsDefaultToTheUserMapperOnes() {
        assertThat(properties(JWT, null, List.of()).roleClaims()).isEqualTo(UserMapper.DEFAULT_ROLE_CLAIMS);
        assertThat(properties(JWT, null, List.of("groups")).roleClaims()).containsExactly("groups");
    }

    @Test
    void mapsThePageRequestToSpringData() {
        PageableModel pageable = new PageableModel(2, 20, new SortModel(List.of(
                new SortModel.Order("name", SortModel.Direction.ASC),
                new SortModel.Order("createdAt", SortModel.Direction.DESC))));

        Pageable springPageable = PageableMapper.toSpringPageable(pageable);

        assertThat(springPageable.getPageNumber()).isEqualTo(2);
        assertThat(springPageable.getPageSize()).isEqualTo(20);
        assertThat(springPageable.getSort())
                .containsExactly(Sort.Order.asc("name"), Sort.Order.desc("createdAt"));
    }

    @Test
    void missingPageRequestIsUnpagedAndEmptySortIsUnsorted() {
        assertThat(PageableMapper.toSpringPageable(null).isPaged()).isFalse();
        assertThat(PageableMapper.toSpringSort(SortModel.empty()).isUnsorted()).isTrue();
    }

    @Test
    void authenticationExposesTheUserItsRolesAndTheTokenScopes() {
        Map<String, Object> claims = Map.of("sub", "user-1", "email", "jane@doe.io", "roles", List.of("ADMIN"),
                "scope", "orders:read  orders:write", "scp", List.of("orders:read"));

        Authentication authentication = AuthenticatedUserAuthentication.of(new UserMapper(), claims, "token");

        assertThat(authentication.getPrincipal()).isInstanceOfSatisfying(AuthenticatedUser.class,
                user -> assertThat(user.email()).isEqualTo("jane@doe.io"));
        assertThat(authentication.getName()).isEqualTo("user-1");
        assertThat(authentication.getCredentials()).isEqualTo("token");
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN", "SCOPE_orders:read", "SCOPE_orders:write");
    }

    @Test
    void aTokenWithoutSubjectHasBadCredentials() {
        assertThatExceptionOfType(BadCredentialsException.class)
                .isThrownBy(() -> AuthenticatedUserAuthentication.of(new UserMapper(), Map.of("scope", "x"), "token"))
                .withMessageContaining("subject");
    }

    @Test
    void securityProblemsAreProblemDetailsAndOnlyTheUnauthorizedOneChallenges() {
        assertThat(SecurityProblem.UNAUTHORIZED.status().value()).isEqualTo(401);
        assertThat(SecurityProblem.UNAUTHORIZED.headers().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(SecurityProblem.UNAUTHORIZED.headers().getFirst(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
        assertThat(SecurityProblem.UNAUTHORIZED.body())
                .isEqualTo("{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401,"
                        + "\"detail\":\"A valid bearer token is required\"}");
        assertThat(SecurityProblem.FORBIDDEN.headers().containsHeader(HttpHeaders.WWW_AUTHENTICATE)).isFalse();
        assertThat(SecurityProblem.FORBIDDEN.body()).contains("\"status\":403");
    }
}
