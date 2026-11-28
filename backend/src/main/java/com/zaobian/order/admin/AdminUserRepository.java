package com.zaobian.order.admin;

import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AdminUserRepository {

    private final JdbcClient jdbcClient;

    public AdminUserRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<AdminUser> findByUsername(String username) {
        return jdbcClient.sql("""
                        select username, password_hash, display_name, active
                        from admin_users
                        where username = :username
                        """)
                .param("username", username)
                .query((rs, rowNum) -> new AdminUser(
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        rs.getString("display_name"),
                        rs.getBoolean("active")
                ))
                .optional();
    }

    public void insert(
            String username,
            String passwordHash,
            String displayName
    ) {
        jdbcClient.sql("""
                        insert into admin_users (username, password_hash, display_name)
                        values (:username, :passwordHash, :displayName)
                        """)
                .param("username", username)
                .param("passwordHash", passwordHash)
                .param("displayName", displayName)
                .update();
    }
}
