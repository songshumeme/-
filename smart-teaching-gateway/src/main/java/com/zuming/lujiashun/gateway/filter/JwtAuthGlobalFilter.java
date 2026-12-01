package com.zuming.lujiashun.gateway.filter;

import com.zuming.lujiashun.common.util.TokenParseUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 网关全局 JWT 鉴权过滤器
 */
@Slf4j
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    /** 放行路径（无需 Token） */
    private static final List<String> PERMIT_PATHS = List.of(
            "/api/auth/register",
            "/api/auth/student/register",
            "/api/auth/login",
            "/",                    // 前端首页
            "/index.html",          // 前端页面
            "/style.css",           // 前端样式
            "/app.js",              // 前端脚本
            "/*.css",               // CSS 静态资源
            "/*.js",                // JS 静态资源
            "/*.ico",               // 图标
            "/*.png",               // 图片
            "/*.svg",               // 矢量图
            "/favicon.ico",         // 浏览器图标
            "/doc.html",            // Knife4j文档
            "/webjars/**",          // 静态资源
            "/v3/api-docs/**"       // OpenAPI文档
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod().name();

        // OPTIONS 预检请求直接放行（CORS）
        if ("OPTIONS".equalsIgnoreCase(method)) {
            log.debug("OPTIONS 预检请求放行: {}", path);
            return chain.filter(exchange);
        }

        // 放行白名单路径
        if (isPermitPath(path)) {
            log.debug("白名单路径放行: {}", path);
            return chain.filter(exchange);
        }

        log.debug("需要鉴权的路径: {} {}", method, path);

        // 提取 Token
        String token = extractToken(request);
        if (!StringUtils.hasText(token)) {
            log.warn("请求缺少 Token: {}", path);
            return unauthorized(exchange, "未提供认证Token");
        }

        // 解析并校验 Token
        Claims claims = TokenParseUtil.parse(jwtSecret, token);
        if (claims == null) {
            log.warn("Token 无效或已过期: {}", path);
            return unauthorized(exchange, "Token无效或已过期");
        }

        // 将用户信息透传到下游服务
        String userId = claims.getSubject();
        String username = claims.get("username", String.class);
        String role = claims.get("role", String.class);

        ServerHttpRequest modifiedRequest = request.mutate()
                .header("X-User-Id", userId)
                .header("X-User-Name", username != null ? username : "")
                .header("X-User-Role", role != null ? role : "")
                .build();

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    /**
     * 判断路径是否在白名单中
     */
    private boolean isPermitPath(String path) {
        return PERMIT_PATHS.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    /**
     * 从 Authorization 头提取 Bearer Token
     */
    private String extractToken(ServerHttpRequest request) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }

    /**
     * 返回 401 未授权响应
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(
                new MediaType("application", "json", StandardCharsets.UTF_8));

        String body = String.format("{\"code\":401,\"message\":\"%s\",\"data\":null,\"timestamp\":%d}",
                message, System.currentTimeMillis());
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        // 在 NettyRoutingFilter 之前执行，保证鉴权优先
        return -100;
    }
}
