package com.zaobian.order.admin;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.zaobian.order.common.ApiException;

@Service
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordHasher passwordHasher;
    private final AdminTokenService tokenService;

    public AdminAuthService(
            AdminUserRepository adminUserRepository,
            PasswordHasher passwordHasher,
            AdminTokenService tokenService
    ) {
        this.adminUserRepository = adminUserRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
    }

    public AdminSession login(String username, String password) {
        AdminUser user = adminUserRepository.findByUsername(username == null ? "" : username.trim())
                .filter(AdminUser::active)
                .orElseThrow(this::invalidCredentials);
        if (!passwordHasher.matches(password == null ? "" : password, user.passwordHash())) {
            throw invalidCredentials();
        }
        return tokenService.create(user.username(), user.displayName());
    }

    public String requireUsername(String authorization) {
        return tokenService.requireUsername(authorization);
    }

    private ApiException invalidCredentials() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_ADMIN_CREDENTIALS",
                "管理员账号或密码错误"
        );
    }
}
