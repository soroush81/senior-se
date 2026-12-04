package com.ega.identity;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
class AuditLogoutHandler implements LogoutHandler {

    private final AuditLog audit;

    AuditLogoutHandler(AuditLog audit) {
        this.audit = audit;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof EgaPrincipal p) {
            audit.record(p.userId(), "LOGOUT", request, null);
        }
    }
}
