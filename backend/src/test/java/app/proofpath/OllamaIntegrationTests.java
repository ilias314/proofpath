package app.proofpath;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.status;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** The default, free provider against a fake Ollama server. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OllamaIntegrationTests {

    @RegisterExtension
    static final WireMockExtension OLLAMA = WireMockExtension.newInstance().options(options().dynamicPort()).build();

    @DynamicPropertySource
    static void fakeServer(DynamicPropertyRegistry registry) {
        registry.add("proofpath.ai.ollama-url", OLLAMA::baseUrl);
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("delete from posting");
        jdbc.update("delete from ai_call_log");
    }

    private String savePosting() throws Exception {
        var body = send("/api/postings",
                "{\"text\":\"Internship: you write Java services and run them with Docker every day.\"}")
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions send(String url, String json) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(url).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void analysesWithoutAKeyAndCostsNothing() throws Exception {
        OLLAMA.stubFor(post(urlEqualTo("/api/chat")).willReturn(okJson("""
                {"message":{"role":"assistant","content":"{\\"title\\":\\"Internship\\",\\"company\\":null,\\"location\\":null,\\"language\\":\\"en\\",\\"requirements\\":[{\\"rawText\\":\\"Java\\",\\"slug\\":\\"java\\",\\"importance\\":\\"must\\"}]}"},
                 "done_reason":"stop","prompt_eval_count":1500,"eval_count":120}""")));

        send("/api/postings/" + savePosting() + "/analysis", "")
                .andExpect(jsonPath("$.requirements[*].skillSlug", containsInAnyOrder("java", "docker")));

        var sent = OLLAMA.getAllServeEvents().getFirst().getRequest().getBodyAsString();
        assertThat(sent).contains("qwen2.5-coder:7b", "\"additionalProperties\":false", "num_ctx");
        assertThat(jdbc.queryForObject("select sum(cost_usd) from ai_call_log", java.math.BigDecimal.class))
                .isZero();
    }

    @Test
    void saysHowToGetAMissingModel() throws Exception {
        OLLAMA.stubFor(post(urlEqualTo("/api/chat")).willReturn(status(404)));

        send("/api/postings/" + savePosting() + "/analysis", "")
                .andExpect(jsonPath("$.code").value("AI_MODEL_MISSING"));
    }

    @Test
    void reportsThatOllamaFailed() throws Exception {
        OLLAMA.stubFor(post(urlEqualTo("/api/chat")).willReturn(status(500)));

        send("/api/postings/" + savePosting() + "/analysis", "")
                .andExpect(jsonPath("$.code").value("AI_UNAVAILABLE"));
    }
}
