package com.match.auth;

import cn.dev33.satoken.stp.StpUtil;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    public record UserProfile(long id, String username, List<String> roles, List<String> permissions) {}

    public record LoginResult(String token, String tokenType, long expiresIn, UserProfile user) {
        @Override
        public String toString() {
            return "LoginResult[userId=" + user.id() + "]";
        }
    }

    private final AccountMapper accounts;

    public AuthService(AccountMapper accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public UserProfile register(String username, String password) {
        String canonical = username.toLowerCase(Locale.ROOT);
        String hash = PasswordHash.encode(password);
        long id = accounts.nextId();
        try {
            accounts.insertUser(id, canonical, hash);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }
        if (accounts.grant(id, "JOB_SEEKER") != 1) {
            // 基础角色未初始化时整笔回滚，不创建无权限的残缺账号。
            throw new IllegalStateException("缺少默认角色");
        }
        return profile(id, canonical);
    }

    public LoginResult login(String username, String password) {
        String canonical = username.toLowerCase(Locale.ROOT);
        AccountMapper.LoginRow account = accounts.findLogin(canonical);
        boolean matches = PasswordHash.matches(password, account == null ? null : account.passwordHash());
        if (account == null || !matches || account.status() != 1) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        UserProfile user = profile(account.id(), canonical);
        StpUtil.login(account.id());
        return new LoginResult(StpUtil.getTokenValue(), "Bearer", StpUtil.getTokenTimeout(), user);
    }

    String requireActiveUsername(long id) {
        String username = accounts.activeUsername(id);
        if (username == null) {
            StpUtil.logout(id);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效");
        }
        return username;
    }

    UserProfile profile(long id, String username) {
        return new UserProfile(id, username, accounts.roles(id), accounts.permissions(id));
    }
}
