package com.zaobian.order.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private final AdminUserRepository adminUserRepository;
    private final PasswordHasher passwordHasher;
    private final String username;
    private final String password;
    private final String displayName;

    public AdminBootstrap(
            AdminUserRepository adminUserRepository,
            PasswordHasher passwordHasher,
            @Value("${app.admin.default-username:admin}") String username,
            @Value("${app.admin.default-password:admin123}") String password,
            @Value("${app.admin.display-name:门店管理员}") String displayName
    ) {
        this.adminUserRepository = adminUserRepository;
        this.passwordHasher = passwordHasher;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminUserRepository.findByUsername(username).isPresent()) {
            return;
        }
        adminUserRepository.insert(
                username,
                passwordHasher.hash(password),
                displayName
        );
    }
}
