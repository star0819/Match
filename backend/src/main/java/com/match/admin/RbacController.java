package com.match.admin;

import com.match.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 · 角色与权限")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin")
public class RbacController {
    public record RolesInput(
            @NotEmpty @Size(max = 3)
            List<@NotBlank @Pattern(regexp = "[A-Z_]{3,64}") String> roleCodes
    ) {}

    private final RbacService service;

    public RbacController(RbacService service) {
        this.service = service;
    }

    @GetMapping("/roles")
    @Operation(summary = "查看角色字典")
    public ApiResponse<List<RbacMapper.Item>> roles() {
        return ApiResponse.ok(service.roles());
    }

    @GetMapping("/permissions")
    @Operation(summary = "查看权限字典")
    public ApiResponse<List<RbacMapper.Item>> permissions() {
        return ApiResponse.ok(service.permissions());
    }

    @GetMapping("/users/{id}/roles")
    @Operation(summary = "查看指定账号已分配的角色")
    public ApiResponse<RbacService.UserRoles> userRoles(@PathVariable @Positive long id) {
        return ApiResponse.ok(service.userRoles(id));
    }

    @PutMapping("/users/{id}/roles")
    @Operation(summary = "全量替换指定账号的角色，不能修改自己")
    public ApiResponse<RbacService.UserRoles> replaceRoles(@PathVariable @Positive long id,
                                                            @Valid @RequestBody RolesInput input) {
        return ApiResponse.ok(service.replaceRoles(id, input.roleCodes()));
    }
}
