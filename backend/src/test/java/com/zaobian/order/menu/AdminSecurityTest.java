package com.zaobian.order.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.zaobian.order.admin.AdminSession;
import com.zaobian.order.admin.AdminTokenService;
import com.zaobian.order.admin.PasswordHasher;
import com.zaobian.order.common.ApiException;

class AdminSecurityTest {

    @Test
    void passwordHashRoundTrips() {
        PasswordHasher hasher = new PasswordHasher();
        String encoded = hasher.hash("a-strong-password");

        assertThat(hasher.matches("a-strong-password", encoded)).isTrue();
        assertThat(hasher.matches("wrong-password", encoded)).isFalse();
    }

    @Test
    void signedAdminTokenRejectsTampering() {
        AdminTokenService tokens = new AdminTokenService(
                "test-secret-that-is-long-enough-for-hmac",
                600
        );
        AdminSession session = tokens.create("admin", "门店管理员");

        assertThat(tokens.requireUsername("Bearer " + session.token())).isEqualTo("admin");
        assertThatThrownBy(() -> tokens.requireUsername("Bearer " + session.token() + "x"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> tokens.requireUsername(null))
                .isInstanceOf(ApiException.class);
    }
}
