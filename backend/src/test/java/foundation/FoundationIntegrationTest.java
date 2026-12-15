package foundation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.pagination.DialectFactory;
import com.match.MatchApplication;
import com.match.common.ApiResponse;
import com.match.common.PageQuery;
import com.match.common.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.stream.Stream;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(classes = {MatchApplication.class, FoundationIntegrationTest.Probe.class},
        properties = "spring.datasource.url=jdbc:h2:mem:match_base;MODE=Oracle")
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@ActiveProfiles("test")
class FoundationIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired SqlSessionFactory sessionFactory;

    // Outside com.match so that no probe or test mapper can leak into another application context.
    @RestController
    static class Probe {
        record Input(@NotBlank String name) {}

        @PostMapping("/probe")
        ApiResponse<String> echo(@Valid @RequestBody Input input) {
            return ApiResponse.ok(input.name());
        }

        @GetMapping("/api/probe")
        ApiResponse<Void> corsTarget() {
            return ApiResponse.ok();
        }

        @GetMapping("/probe/page")
        ApiResponse<PageQuery> page(@Valid @ModelAttribute PageQuery page) {
            return ApiResponse.ok(page);
        }

        @GetMapping("/probe/error/{type}")
        void error(@PathVariable String type) {
            throw switch (type) {
                case "login" -> new NotLoginException("private-value", "login", NotLoginException.NOT_TOKEN);
                case "permission" -> new NotPermissionException("private-value");
                case "role" -> new NotRoleException("private-value");
                case "conflict" -> new ResponseStatusException(HttpStatus.CONFLICT, "账号已存在");
                default -> new IllegalStateException("private-value");
            };
        }
    }

    @Test
    void validatesJsonWithoutEchoingRejectedFields() throws Exception {
        mvc.perform(post("/probe").contentType("application/json").content("""
                {"name":"李"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value("李"));

        for (String payload : new String[]{"{\"name\":\"\",\"password\":\"secret-value\"}", "{secret-value"}) {
            mvc.perform(post("/probe").contentType("application/json").content(payload))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400))
                    .andExpect(content().string(not(containsString("secret-value"))));
        }
    }

    static Stream<Arguments> errors() {
        return Stream.of(Arguments.of("login", 401), Arguments.of("permission", 403),
                Arguments.of("role", 403), Arguments.of("conflict", 409), Arguments.of("internal", 500));
    }

    @ParameterizedTest
    @MethodSource("errors")
    void mapsExceptions(String type, int statusCode) throws Exception {
        var result = mvc.perform(get("/probe/error/" + type))
                .andExpect(status().is(statusCode)).andExpect(jsonPath("$.code").value(statusCode))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(content().string(not(containsString("private-value"))));
        if (statusCode == 409) result.andExpect(jsonPath("$.message").value("账号已存在"));
    }

    @Test
    void keepsFrameworkStatusAndHeaders() throws Exception {
        mvc.perform(get("/probe")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.code").value(405));
        mvc.perform(get("/probe/missing")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void acceptsOnlyConfiguredOriginsBeforeAuthentication() throws Exception {
        String allowed = "http://localhost:5173";
        mvc.perform(options("/api/probe").header("Origin", allowed)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", allowed))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        mvc.perform(options("/api/probe").header("Origin", "https://not-allowed.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void servesDocumentationInDevelopmentContexts() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/doc.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("webjars/knife4j")));
    }

    @Test
    void validatesPageBoundsAndDefaults() throws Exception {
        mvc.perform(get("/probe/page")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1)).andExpect(jsonPath("$.data.size").value(10));
        for (String query : new String[]{"page=0", "size=-1", "size=101", "page=abc"}) {
            mvc.perform(get("/probe/page?" + query)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    @Test
    void usesOnlyBearerHeaderForTokens(@Autowired SaTokenConfig config) {
        assertThat(config.getTokenName()).isEqualTo("Authorization");
        assertThat(config.getTokenPrefix()).isEqualTo("Bearer");
        assertThat(config.getIsReadHeader()).isTrue();
        assertThat(config.getIsReadBody()).isFalse();
        assertThat(config.getIsReadCookie()).isFalse();
        assertThat(config.getIsShare()).isFalse();
    }

    @Test
    void usesPre12cRownumAndBoundsPageSize(@Autowired MybatisPlusInterceptor plugins) {
        var pagination = (PaginationInnerInterceptor) plugins.getInterceptors().getLast();
        var sql = DialectFactory.getDialect(pagination.getDbType())
                .buildPaginationSql("SELECT id FROM example ORDER BY id", 10, 5).getDialectSql();
        assertThat(sql).containsIgnoringCase("ROWNUM").doesNotContainIgnoringCase("OFFSET");
        assertThat(pagination.getMaxLimit()).isEqualTo(100L);
    }

    interface PageMapper {
        @Select("""
                SELECT 1 AS id FROM dual UNION ALL SELECT 2 FROM dual
                UNION ALL SELECT 3 FROM dual UNION ALL SELECT 4 FROM dual ORDER BY id
                """)
        IPage<Long> find(IPage<Long> page);
    }

    @Test
    void appliesPaginationToAnActualMapperOnH2InOracleMode() {
        sessionFactory.getConfiguration().addMapper(PageMapper.class);
        try (var session = sessionFactory.openSession()) {
            var result = PageResult.from(session.getMapper(PageMapper.class).find(new PageQuery(2, 2).toPage()));
            assertThat(result.page()).isEqualTo(2);
            assertThat(result.total()).isEqualTo(4);
            assertThat(result.records()).containsExactly(3L, 4L);
        }
    }
}
