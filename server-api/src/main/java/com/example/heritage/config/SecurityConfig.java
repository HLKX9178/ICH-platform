package com.example.heritage.config;

import com.example.heritage.security.JwtAuthenticationFilter;
import com.example.heritage.security.RestAccessDeniedHandler;
import com.example.heritage.security.RestAuthEntryPoint;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 安全配置。
 *
 * <p>三条容易踩的坑，都在这里一次处理掉：</p>
 * <ol>
 *   <li>{@code hasRole("ADMIN")} 会自动加 {@code ROLE_} 前缀，
 *       因此 authority 必须是 {@code ROLE_ADMIN}；</li>
 *   <li>过滤器内抛出的异常不走 {@code @RestControllerAdvice}，
 *       必须配 entryPoint / accessDeniedHandler；</li>
 *   <li>{@code /auth/refresh} 必须放行，否则 access 过期后就再也刷不了。</li>
 * </ol>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            JwtAuthenticationFilter jwtAuthenticationFilter,
                                            RestAuthEntryPoint authEntryPoint,
                                            RestAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                // 无状态 JWT，不落 session，因此 CSRF 也无从谈起
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // Spring Security 6 默认对所有 DispatcherType 做鉴权，包括 ASYNC 与 ERROR。
                        // SSE 结束时容器会发起一次 ASYNC 派发，此时 SecurityContext 已经清空，
                        // 会被当成匿名用户拒掉；响应已提交改不了状态码，Tomcat 只能掐断连接，
                        // 前端看到的就是"流莫名断在半截"。这两类派发不承载业务语义，直接放行。
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // 认证入口：登录、刷新、退出；刷新必须放行，否则形成死锁
                        .requestMatchers("/auth/**").permitAll()
                        // 游客可读的内容接口
                        .requestMatchers("/public/**").permitAll()
                        // 静态资源与错误页
                        .requestMatchers("/files/**", "/error").permitAll()
                        // 接口文档。注意 .yaml 后缀必须单独列：
                        // Ant 的 `/v3/api-docs/**` 只匹配带斜杠的子路径，不匹配 `/v3/api-docs.yaml`
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/inheritor/**").hasAnyRole("INHERITOR", "ADMIN")
                        // 拍图识非遗游客也能试：限流在 Service 层按 IP 做，不靠鉴权兜底
                        .requestMatchers("/api/ai/identify").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * BCrypt 强度用默认 10：单次约 60ms，登录场景可接受；
     * 调到 12 会让登录慢到 250ms，答辩现场连点几次就能感觉出卡。
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * CORS 只放开本地两个前端端口。
     *
     * <p>refresh token 走 HttpOnly Cookie，靠 {@code allowCredentials=true} 传递；
     * 因此不能写 {@code allowedOrigins("*")}——浏览器会直接拒绝这种组合。</p>
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("X-Trace-Id"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
