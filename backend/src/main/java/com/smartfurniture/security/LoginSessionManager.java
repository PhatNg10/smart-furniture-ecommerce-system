package com.smartfurniture.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.stereotype.Component;

/** Mở và đóng phiên đăng nhập. */
@Component
@RequiredArgsConstructor
public class LoginSessionManager {

    private final SecurityContextRepository securityContextRepository;
    private final FindByIndexNameSessionRepository<?> sessionRepository;

    /** Mở phiên cho người vừa nhập đúng mật khẩu. */
    public void open(CurrentUser user, HttpServletRequest request, HttpServletResponse response) {
        // Bỏ phiên cũ để mã phiên luôn đổi sau khi đăng nhập, tránh bị người khác gài sẵn mã phiên
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        // Spring Security quy ước tên quyền bắt đầu bằng ROLE_
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                user, null, AuthorityUtils.createAuthorityList("ROLE_" + user.role())));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    /** Đóng mọi phiên của một tài khoản, dùng khi khóa tài khoản hoặc đổi quyền. */
    public void closeAll(String principalName) {
        closeAllExcept(principalName, null);
    }

    /** Đóng mọi phiên của một tài khoản, trừ phiên đang dùng. */
    public void closeAllExcept(String principalName, String keptSessionId) {
        for (String sessionId : sessionRepository.findByPrincipalName(principalName).keySet()) {
            if (!sessionId.equals(keptSessionId)) {
                sessionRepository.deleteById(sessionId);
            }
        }
    }
}
