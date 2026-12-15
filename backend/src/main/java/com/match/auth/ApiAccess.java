package com.match.auth;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class ApiAccess implements WebMvcConfigurer {
    static final String USERNAME = "match.activeUsername";
    private final AuthService accounts;

    public ApiAccess(AuthService accounts) {
        this.accounts = accounts;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 先校验会话和数据库状态，再执行各模块的 Sa-Token 角色、权限注解。
        registry.addInterceptor(new SaInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                                     Object handler) throws Exception {
                if (CorsUtils.isPreFlightRequest(request)) {
                    return true;
                }
                String username = accounts.requireActiveUsername(StpUtil.getLoginIdAsLong());
                request.setAttribute(USERNAME, username);
                return super.preHandle(request, response, handler);
            }
        }).addPathPatterns("/api/**")
          .excludePathPatterns("/api/auth/register", "/api/auth/login");
    }
}
