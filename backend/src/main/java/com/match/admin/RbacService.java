package com.match.admin;

import cn.dev33.satoken.stp.StpUtil;
import com.match.auth.AccountMapper;
import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RbacService {
    public record UserRoles(long userId, List<String> roleCodes) {}

    private final RbacMapper rbac;
    private final AccountMapper accounts;

    public RbacService(RbacMapper rbac, AccountMapper accounts) {
        this.rbac = rbac;
        this.accounts = accounts;
    }

    public List<RbacMapper.Item> roles() {
        checkRead();
        return rbac.roles();
    }

    public List<RbacMapper.Item> permissions() {
        checkRead();
        return rbac.permissions();
    }

    public UserRoles userRoles(long userId) {
        checkRead();
        if (rbac.findUser(userId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return new UserRoles(userId, rbac.assignedRoles(userId));
    }

    @Transactional
    public UserRoles replaceRoles(long userId, List<String> codes) {
        checkWrite();
        long actorId = StpUtil.getLoginIdAsLong();
        if (actorId == userId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "不能修改自己的角色");
        }
        if (codes.isEmpty() || new HashSet<>(codes).size() != codes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色不能为空或重复");
        }
        // 以相同顺序锁定双方，再复核管理员授权，防止两名管理员并发撤销对方的权限。
        if (rbac.lockUsers(actorId, userId).size() != 2) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        checkWrite();

        rbac.clearRoles(userId);
        for (String code : codes) {
            if (accounts.grant(userId, code) != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色不存在");
            }
        }
        return new UserRoles(userId, rbac.assignedRoles(userId));
    }

    private static void checkRead() {
        StpUtil.checkRole("ADMIN");
        StpUtil.checkPermission("admin:rbac:read");
    }

    private static void checkWrite() {
        StpUtil.checkRole("ADMIN");
        StpUtil.checkPermission("admin:rbac:write");
    }
}
