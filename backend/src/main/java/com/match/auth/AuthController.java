package com.match.auth;

import cn.dev33.satoken.stp.StpUtil;
import com.match.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "账号与会话")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record Credentials(
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9][a-zA-Z0-9._-]{2,63}",
                    message = "用户名应为 3–64 位英文字母、数字、点、下划线或短横线，以字母或数字开头")
            String username,
            @NotBlank @Size(min = 8, max = 128, message = "密码长度应为 8–128 位")
            String password
    ) {
        @Override
        public String toString() {
            return "Credentials[redacted]";
        }
    }

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @Operation(summary = "注册求职者账号（不自动登录）")
    public ApiResponse<AuthService.UserProfile> register(@Valid @RequestBody Credentials input) {
        return ApiResponse.ok(auth.register(input.username(), input.password()));
    }

    @PostMapping("/login")
    @Operation(summary = "登录，返回 Bearer 令牌及有效秒数")
    public ApiResponse<AuthService.LoginResult> login(@Valid @RequestBody Credentials input) {
        return ApiResponse.ok(auth.login(input.username(), input.password()));
    }

    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/me")
    @Operation(summary = "当前账号、角色及权限")
    public ApiResponse<AuthService.UserProfile> me(@RequestAttribute(ApiAccess.USERNAME) String username) {
        return ApiResponse.ok(auth.profile(StpUtil.getLoginIdAsLong(), username));
    }

    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/logout")
    @Operation(summary = "退出当前会话")
    public ApiResponse<Void> logout() {
        StpUtil.logout();
        return ApiResponse.ok();
    }
}
