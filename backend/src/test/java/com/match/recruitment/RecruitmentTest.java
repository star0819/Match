package com.match.recruitment;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:recruit;MODE=Oracle;DB_CLOSE_DELAY=-1","match.ai.url="})
@ActiveProfiles("test")
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
@Sql(scripts={"classpath:db/oracle/01_schema.sql","classpath:db/oracle/02_rbac.sql","classpath:db/oracle/03_recruitment.sql"},
        executionPhase=Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class RecruitmentTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String body, int status) throws Exception {
        return mvc.perform(request.header("Authorization", token).contentType("application/json").content(body))
                .andExpect(status().is(status));
    }

    private String data(ResultActions result, String path) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body,"$.data" + path).toString();
    }

    private String user(String name, int role) throws Exception {
        String body = "{\"username\":\""+name+"\",\"password\":\"valid-password\"}";
        long id = Long.parseLong(data(call(post("/api/auth/register"), "", body, 200), ".id"));
        db.update("UPDATE SYS_USER_ROLE SET ROLE_ID=? WHERE USER_ID=?", role, id);
        return "Bearer " + data(call(post("/api/auth/login"), "", body, 200), ".token");
    }

    @Test
    void hiringWorkflow() throws Exception {
        String admin = user("manager",1), hr = user("company",2), other = user("outsider",2), seeker = user("applicant",3);
        String company = data(call(post("/api/companies"),hr,"{\"name\":\"示例\",\"creditCode\":\"123456789012345678\"}",200),"");
        call(get("/api/admin/companies"),admin,"",200).andExpect(jsonPath("$.data.total").value(1));
        String job = "{\"title\":\"Java\",\"city\":\"杭州\",\"details\":\"开发\",\"skills\":[\"Java\",\"Redis\"],\"companyId\":"+company+"}";
        call(post("/api/jobs"),hr,job,409);
        String review = "{\"approved\":true}";
        call(put("/api/admin/companies/"+company+"/review"),hr,review,403);
        call(put("/api/admin/companies/"+company+"/review"),admin,review,200);
        call(post("/api/jobs"),other,job,403);
        String id = data(call(post("/api/jobs"),hr,job,200),"");
        call(get("/api/jobs"),seeker,"",200).andExpect(jsonPath("$.data.total").value(0));
        call(put("/api/admin/jobs/"+id+"/review"),admin,review,200);
        call(get("/api/jobs?keyword=java"),seeker,"",200).andExpect(jsonPath("$.data.records[0].title").value("Java"));
        call(get("/api/jobs"),seeker,"",200).andExpect(jsonPath("$.data.total").value(1));
        String resume = data(call(post("/api/resumes"),seeker,"{\"text\":\"本科，JavaScript Redis\"}",200),".id");
        String body = "{\"jobId\":"+id+",\"resumeId\":"+resume+"}";
        String stranger = user("another",3);
        call(get("/api/resumes/"+resume),stranger,"",404);
        call(post("/api/matches"),stranger,body,404);
        call(post("/api/deliveries"),stranger,body,404);
        call(post("/api/matches"),seeker,body,200).andExpect(jsonPath("$.data.score").value(50));
        String delivery = data(call(post("/api/deliveries"),seeker,body,200),"");
        call(post("/api/deliveries"),seeker,body,409);
        String url = "/api/deliveries/"+delivery;
        call(get(url+"/match"),other,"",404);
        call(get(url+"/match"),hr,"",200).andExpect(jsonPath("$.data.matched[0]").value("redis"))
                .andExpect(jsonPath("$.data.missing[0]").value("java"));
        call(put(url+"/decision"),hr,"{\"hired\":true}",409);
        call(post(url+"/interview"),hr,"{\"startsAt\":\"2000-01-01T09:00:00\",\"place\":\"A\"}",400);
        call(get(url+"/resume"),other,"",404);
        call(get(url+"/resume"),hr,"",200).andExpect(jsonPath("$.data.education").value("本科"));
        String meeting = "{\"startsAt\":\"2099-01-01T09:00:00\",\"place\":\"会议室\"}";
        call(post(url+"/interview"),other,meeting,404);
        call(post(url+"/interview"),hr,meeting,200);
        call(post(url+"/interview"),hr,meeting,409);
        call(get("/api/deliveries"),seeker,"",200).andExpect(jsonPath("$.data.records[0].place").value("会议室"));
        call(put(url+"/decision"),hr,"{\"hired\":true}",200);
        call(put(url+"/decision"),hr,"{\"hired\":false}",409);
        call(get("/api/messages"),seeker,"",200).andExpect(jsonPath("$.data.total").value(2));
        String message = data(call(get("/api/messages?page=2&size=1"),seeker,"",200),".records[0].id");
        call(put("/api/messages/"+message+"/read"),other,"",404);
        call(put("/api/messages/"+message+"/read"),seeker,"",200);
        call(get("/api/admin/recruitment/stats"),admin,"",200).andExpect(jsonPath("$.data.interviews").value(1));
        call(put("/api/jobs/"+id+"/close"),hr,"",200);
        call(get("/api/jobs/"+id),seeker,"",404);
        call(post("/api/matches"),seeker,body,409);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void rejectedApplicationsCanBeCorrectedOnlyByOwner() throws Exception {
        String admin = user("auditor",1), owner = user("publisher",2), other = user("anotherhr",2);
        String company = "{\"name\":\"测试\",\"creditCode\":\"123456789012345679\"}";
        String id = data(call(post("/api/companies"),owner,company,200),"");
        call(post("/api/companies"),other,company,409);
        String retry = "/api/companies/"+id+"/resubmit";
        String review = "/api/admin/companies/"+id+"/review";
        call(put(retry),owner,company,409);
        call(put(review),admin,"{\"approved\":false}",200);
        call(put(retry),other,company,403);
        call(put(retry),owner,company,200);
        call(put(review),admin,"{\"approved\":true}",200);
        call(put(retry),owner,company,409);
        String job = "{\"companyId\":"+id+",\"title\":\"开发\",\"city\":\"上海\",\"details\":\"服务端\",\"skills\":[\"K8s\"]}";
        String jobId = data(call(post("/api/jobs"),owner,job,200),"");
        String edit = "/api/jobs/"+jobId+"/resubmit";
        String audit = "/api/admin/jobs/"+jobId+"/review";
        call(put(audit),admin,"{\"approved\":false}",200);
        call(put(edit),other,job,403);
        call(put(edit),owner,job.replace("K8s","Rust"),200);
        call(get("/api/jobs/"+jobId),owner,"",404);
        call(put(audit),admin,"{\"approved\":true}",200);
        call(get("/api/jobs?keyword=Rust"),owner,"",200).andExpect(jsonPath("$.data.records[0].skills").value("rust"));
        call(put(edit),owner,job,409);
    }
}
