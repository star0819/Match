package com.match.auth;

import cn.dev33.satoken.stp.StpInterface;
import java.util.List;
import org.springframework.stereotype.Component;

/** 只用会话识别用户，不把角色或权限固化进令牌，撤权后下一次请求立即生效。 */
@Component
public class DatabaseRbac implements StpInterface {
    private final AccountMapper accounts;

    public DatabaseRbac(AccountMapper accounts) {
        this.accounts = accounts;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return accounts.permissions(Long.parseLong(loginId.toString()));
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return accounts.roles(Long.parseLong(loginId.toString()));
    }
}
