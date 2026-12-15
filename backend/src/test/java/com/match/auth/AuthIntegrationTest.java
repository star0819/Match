package com.match.auth;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.context.jdbc.Sql.ExecutionPhase.BEFORE_TEST_CLASS;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:match_auth;MODE=Oracle;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
@Sql(scripts = {"classpath:db/oracle/01_schema.sql", "classpath:db/oracle/02_rbac.sql"},
        executionPhase = BEFORE_TEST_CLASS)
class AuthIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void registrationLoginAndLogoutUseHeaderOnlyAndNeverReturnThePassword() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("shortpwd", "short")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));

        long id = register("Applicant");
        String hash = jdbc.queryForObject("SELECT PASSWORD_HASH FROM SYS_USER WHERE ID = ?", String.class, id);
        assertThat(hash).startsWith("pbkdf2-sha256$600000$").doesNotContain("valid-password");

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("APPLICANT", "other-password")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(409));
        assertThat(loginFailure("Applicant")).isEqualTo(loginFailure("NoSuchAccount"));

        String bearer = login("APPLICANT");
        mvc.perform(get("/api/auth/me").param("Authorization", bearer))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value("applicant"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void clientCannotSelectAdminOrSupplyItsOwnAccountStatus() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"extraFields","password":"valid-password",
                                 "roles":["ADMIN"],"roleCodes":["ADMIN"],"status":0}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles.length()").value(1))
                .andExpect(jsonPath("$.data.roles[0]").value("JOB_SEEKER"))
                .andExpect(jsonPath("$.data.permissions").isEmpty());
        String bearer = login("extrafields");
        mvc.perform(get("/api/admin/permissions").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRequiresBothRoleAndPermissionAndRoleChangesAreTransactional() throws Exception {
        long adminId = register("operator");
        long targetId = register("member");
        String member = login("member");
        mvc.perform(get("/api/admin/roles")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/roles").header(HttpHeaders.AUTHORIZATION, member))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(403));
        assign(member, adminId, "ADMIN", 403);

        // 只在本测试的内存库创建管理员，不依赖默认账号/密码。
        jdbc.update("INSERT INTO SYS_USER_ROLE SELECT ?, ID FROM SYS_ROLE WHERE CODE = 'ADMIN'", adminId);
        String admin = login("operator");
        mvc.perform(get("/api/admin/permissions").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].code").value("admin:rbac:read"));
        mvc.perform(get("/api/admin/roles").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3));
        assign(admin, adminId, "JOB_SEEKER", 403);
        assign(admin, 999999L, "RECRUITER", 404);
        assign(admin, targetId, "ADMIN", 200);
        mvc.perform(get("/api/admin/roles").header(HttpHeaders.AUTHORIZATION, member))
                .andExpect(status().isOk());
        assign(admin, targetId, "RECRUITER", 200);
        mvc.perform(get("/api/admin/roles").header(HttpHeaders.AUTHORIZATION, member))
                .andExpect(status().isForbidden());

        // 第二个角色不存在，前一个写入及旧角色删除都必须回滚。
        mvc.perform(put("/api/admin/users/{id}/roles", targetId).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                 {"roleCodes":["JOB_SEEKER","MISSING"]}
                                 """))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/users/{id}/roles", targetId).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.roleCodes.length()").value(1))
                .andExpect(jsonPath("$.data.roleCodes[0]").value("RECRUITER"));

        jdbc.update("""
                DELETE FROM SYS_ROLE_PERMISSION
                WHERE PERMISSION_ID = (SELECT ID FROM SYS_PERMISSION WHERE CODE = 'admin:rbac:write')
                """);
        try {
            assign(admin, targetId, "ADMIN", 403);
        } finally {
            jdbc.update("""
                    INSERT INTO SYS_ROLE_PERMISSION SELECT r.ID, p.ID FROM SYS_ROLE r CROSS JOIN SYS_PERMISSION p
                    WHERE r.CODE = 'ADMIN' AND p.CODE = 'admin:rbac:write'
                    """);
        }
    }

    @Test
    void disabledUsersLoseExistingSessionsAndCannotLoginAgain() throws Exception {
        long id = register("disabled");
        String bearer = login("disabled");
        jdbc.update("UPDATE SYS_USER SET STATUS = 0 WHERE ID = ?", id);
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("disabled", "valid-password")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401));
        jdbc.update("UPDATE SYS_USER SET STATUS = 1 WHERE ID = ?", id);
        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnauthorized());
    }

    private long register(String name) throws Exception {
        String result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(name, "valid-password")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.roles.length()").value(1))
                .andExpect(jsonPath("$.data.roles[0]").value("JOB_SEEKER"))
                .andExpect(jsonPath("$.data.password").doesNotExist())
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(result, "$.data.id").longValue();
    }

    private String login(String name) throws Exception {
        String result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(name, "valid-password")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return "Bearer " + JsonPath.<String>read(result, "$.data.token");
    }

    private String loginFailure(String name) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(name, "invalid-password")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(401))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private void assign(String bearer, long userId, String role, int expectedStatus) throws Exception {
        mvc.perform(put("/api/admin/users/{id}/roles", userId).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"roleCodes":["%s"]}
                                """.formatted(role)))
                .andExpect(status().is(expectedStatus)).andExpect(jsonPath("$.code").value(expectedStatus));
    }

    private String credentials(String username, String password) {
        return """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
    }
}
