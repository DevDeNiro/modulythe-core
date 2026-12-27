package com.modulythe.framework.application.security;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UserMapperTest {

    @Test
    void mapsTheIdentityClaims() {
        AuthenticatedUser user = new UserMapper().toAuthenticatedUser(Map.of(
                "sub", "user-1", "given_name", "Jane", "family_name", "Doe", "email", "jane@doe.io"));

        assertThat(user).isEqualTo(new AuthenticatedUser("user-1", "Jane", "Doe", "jane@doe.io", List.of()));
    }

    @Test
    void missingIdentityClaimsAreEmpty() {
        AuthenticatedUser user = new UserMapper().toAuthenticatedUser(Map.of("sub", "user-1", "email", 42));

        assertThat(user.firstName()).isEmpty();
        assertThat(user.email()).isEmpty();
    }

    @Test
    void defaultRolesAreTheUnionOfRolesAndKeycloakRealmRoles() {
        AuthenticatedUser user = new UserMapper().toAuthenticatedUser(Map.of(
                "sub", "user-1",
                "roles", List.of("ADMIN", "USER"),
                "realm_access", Map.of("roles", List.of("USER", "AUDITOR"))));

        assertThat(user.roles()).containsExactly("ADMIN", "USER", "AUDITOR");
    }

    @Test
    void roleClaimsAreConfigurableAndMayBeNested() {
        UserMapper mapper = new UserMapper(List.of("resource_access.my-api.roles"));

        AuthenticatedUser user = mapper.toAuthenticatedUser(Map.of(
                "sub", "user-1",
                "roles", List.of("IGNORED"),
                "resource_access", Map.of("my-api", Map.of("roles", List.of("EDITOR")))));

        assertThat(user.roles()).containsExactly("EDITOR");
    }

    @Test
    void malformedRoleClaimsAreIgnored() {
        AuthenticatedUser user = new UserMapper().toAuthenticatedUser(Map.of(
                "sub", "user-1", "roles", "ADMIN", "realm_access", List.of("USER")));

        assertThat(user.roles()).isEmpty();
    }

    @Test
    void aTokenWithoutSubjectIsRejected() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new UserMapper().toAuthenticatedUser(Map.of("email", "jane@doe.io")))
                .withMessageContaining("subject");
    }
}
