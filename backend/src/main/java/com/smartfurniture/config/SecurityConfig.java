package com.smartfurniture.config;

import com.smartfurniture.security.SecurityErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

/** Cấu hình đăng nhập, phân quyền và chống giả mạo yêu cầu (CSRF). */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository securityContextRepository,
                                            SecurityErrorHandler errorHandler) throws Exception {
        http
                // Xét từ trên xuống, dòng nào khớp trước thì áp dụng dòng đó
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/register", "/api/auth/login", "/api/staff/auth/login",
                                "/api/auth/forgot-password", "/api/auth/reset-password",
                                "/api/events", "/api/webhooks/sepay").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/products/**", "/api/packages/**", "/api/provinces/**", "/api/install-dates",
                                "/api/cancel-reasons", "/api/return-reasons", "/api/invoices/*").permitAll()
                        // Ảnh hoàn trả là chuyện riêng của khách nên chỉ người đã đăng nhập mới mở được
                        .requestMatchers("/uploads/returns/**").authenticated()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Các trang của frontend, dữ liệu trong trang vẫn phải lấy qua /api
                        .requestMatchers("/", "/*.html", "/products/*", "/packages/*", "/invoices/*",
                                "/staff/**", "/admin/**", "/css/**", "/js/**", "/img/**",
                                "/favicon.ico", "/robots.txt", "/sitemap.xml").permitAll()
                        .requestMatchers("/api/customer/**").hasRole("CUSTOMER")
                        // Quản trị viên không trực chat
                        .requestMatchers("/api/staff/chat/**").hasRole("STAFF")
                        .requestMatchers("/api/staff/**").hasAnyRole("STAFF", "ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // Server gửi mã trong cookie XSRF-TOKEN, giao diện gửi lại mã đó trong header X-XSRF-TOKEN
                .csrf(CsrfConfigurer::spa)
                // SePay không gửi được mã này, yêu cầu của SePay được kiểm tra bằng chữ ký riêng
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/webhooks/sepay"))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // Không dùng trang đăng nhập có sẵn, việc đăng nhập do AuthController xử lý
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .requestCache(cache -> cache.disable());
        return http.build();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
