package com.zaobian.order.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaobian.order.common.ApiError;
import com.zaobian.order.common.ApiException;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AdminAuthService adminAuthService;
    private final ObjectMapper objectMapper;

    public AdminAuthInterceptor(
            AdminAuthService adminAuthService,
            ObjectMapper objectMapper
    ) {
        this.adminAuthService = adminAuthService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler
    ) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        try {
            String username = adminAuthService.requireUsername(
                    request.getHeader("Authorization")
            );
            request.setAttribute("adminUsername", username);
            return true;
        } catch (ApiException exception) {
            response.setStatus(exception.getStatus().value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(
                    response.getWriter(),
                    new ApiError(exception.getCode(), exception.getMessage(), Instant.now())
            );
            return false;
        }
    }
}
