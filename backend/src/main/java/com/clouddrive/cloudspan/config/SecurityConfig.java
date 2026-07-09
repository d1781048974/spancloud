package com.clouddrive.cloudspan.config;

import com.clouddrive.cloudspan.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Spring Security 安全配置
 *
 * 两大核心功能：
 *   1. CORS：允许前端跨域访问
 *   2. JWT 过滤器：无状态认证，替代传统 Session
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtUtil jwtUtil;

    public SecurityConfig(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * CORS（跨域资源共享）配置
     *
     * 为什么需要？
     *   前端地址：http://localhost:5173 （Vite）
     *   后端地址：http://localhost:8080 （Spring Boot）
     *
     *   浏览器有个"同源策略"：不同端口 = 不同源 = 自动拦截请求
     *   不加这个配置 → 浏览器报错 "blocked by CORS policy"
     *   加了 → 后端告诉浏览器"我允许 5173 端口访问我"
     */
    @Bean
    public CorsConfigurationSource corsConfigSource() {
        CorsConfiguration config = new CorsConfiguration();

        // 允许的前端地址（哪个网站可以调这个后端）
        // 允许多个端口（Vite 端口可能自动切换）
        config.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:5174"));

        // 允许的 HTTP 方法
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));

        // 允许的请求头（Authorization 必须放行，否则 JWT 传不过来）
        config.setAllowedHeaders(List.of("*"));

        // 允许携带 Cookie（JWT 不需要 Cookie，但保留以防后用）
        config.setAllowCredentials(true);

        // 对所有路径生效
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 关闭 CSRF（前后端分离用 JWT 不需要 CSRF 保护）
                .csrf(csrf -> csrf.disable())

                // 启用 CORS，使用上面的配置
                .cors(cors -> cors.configurationSource(corsConfigSource()))

                // 无状态，不创建 session
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 路由权限
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/user/register", "/api/user/login").permitAll()
                        .anyRequest().authenticated()
                )

                // JWT 过滤器放在 Spring Security 的密码过滤器之前
                .addFilterBefore(new JwtAuthenticationFilter(jwtUtil), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * JWT 认证过滤器：每个请求进来先检查 Token
     *
     * 流程：
     *   请求到达 → 取 Authorization Header → 截掉 "Bearer " → 验证签名
     *   → 解析 userId → 注入到 SecurityContext（告诉 Spring "这个用户已认证"）
     *   → 放行
     *
     * 如果没 Token 或 Token 无效 → SecurityContext 保持未认证状态
     * → Spring Security 会根据上面的规则拒绝访问（返回 403）
     */
    static class JwtAuthenticationFilter extends OncePerRequestFilter {

        private final JwtUtil jwtUtil;

        public JwtAuthenticationFilter(JwtUtil jwtUtil) {
            this.jwtUtil = jwtUtil;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request,
                                        HttpServletResponse response,
                                        FilterChain chain) throws ServletException, IOException {
            String header = request.getHeader("Authorization");

            if (header != null && header.startsWith("Bearer ")) {
                String token = header.substring(7);  // 去掉 "Bearer " 前缀
                if (jwtUtil.validateToken(token)) {
                    Long userId = jwtUtil.getUserIdFromToken(token);

                    // 创建认证对象，告诉 Spring Security：这个用户已通过认证
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList());
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    // 同时存到 request，方便 Controller 直接取
                    request.setAttribute("userId", userId);
                }
            }

            chain.doFilter(request, response);
        }
    }
}
