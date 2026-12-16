package com.match.recruitment;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;

class ResumeParserTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void localProfileUsesHighestListedDegreeAndSkipsNegatedSkills() {
        var parser = new ResumeParser(json,"","","","");
        var profile = parser.parse(1,2,"本科，硕士，熟悉 K8s 和 JS。没有使用过 Redis");
        assertThat(profile.education()).isEqualTo("硕士");
        assertThat(profile.skills()).isEqualTo("javascript,kubernetes");
    }

    @Test
    void invalidAndUnconfiguredUploadsFailBeforeCallingUpstream() {
        var parser = new ResumeParser(json,"","","","");
        for (var file : List.of(new MockMultipartFile("file","a.pdf","",new byte[0]),
                new MockMultipartFile("file","a.txt","",new byte[5]),
                new MockMultipartFile("file","a.doc","",new byte[5242881]))) {
            assertThatThrownBy(() -> parser.extract(file)).isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("400");
        }
        var pdf = new MockMultipartFile("file","a.pdf","","%PDF-1.7".getBytes());
        assertThatThrownBy(() -> parser.extract(pdf)).hasMessageContaining("503");
    }

    @Test
    void upstreamFailuresNeverBecomeValidProfiles() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals("/error") ? 500 : 200, -1);
            }
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            for (String path : List.of("/error","/malformed")) {
                var parser = new ResumeParser(json,base,base+path,"test","");
                assertThatThrownBy(() -> parser.parse(1,1,"Java")).hasMessageContaining("502");
            }
            var parser = new ResumeParser(json,base,base,"","");
            assertThatThrownBy(() -> parser.parse(1,1,"Java")).hasMessageContaining("503");
            var pdf = new MockMultipartFile("file","a.pdf","","%PDF-1.7".getBytes());
            assertThatThrownBy(() -> parser.extract(pdf)).hasMessageContaining("422");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void parsesDocumentAndFiltersUnsupportedClaims() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        String content = "{\"skills\":[\"Java\",\"java\",\"Redis\"],\"education\":\"本科\"}";
        byte[] reply = json.writeValueAsBytes(Map.of("choices",List.of(Map.of("message",Map.of("content",content)))));
        server.createContext("/", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                byte[] body = exchange.getRequestMethod().equals("PUT") ?
                        "本科 Java".getBytes(StandardCharsets.UTF_8) : reply;
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        try {
            var parser = new ResumeParser(json,base+"/tika",base+"/chat/completions","test","");
            String text = parser.extract(new MockMultipartFile("file","a.pdf","application/pdf","%PDF-1.7".getBytes()));
            var resume = parser.parse(1,1,text);
            assertThat(resume.skills()).isEqualTo("java");
            assertThat(resume.education()).isEqualTo("本科");
            assertThatThrownBy(() -> parser.extract(new MockMultipartFile("file","a.pdf","application/pdf",new byte[]{1})))
                    .isInstanceOf(ResponseStatusException.class);
        } finally {
            server.stop(0);
        }
    }
}
