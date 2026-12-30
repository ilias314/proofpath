package app.proofpath;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The whole posting flow against a fake Claude API. No test calls the paid service. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class PostingFlowIntegrationTests {

    @RegisterExtension
    static final WireMockExtension CLAUDE = WireMockExtension.newInstance().options(options().dynamicPort()).build();

    private static final String TEXT = """
            Backend internship at Example GmbH in Berlin. You know Java and Spring Boot.
            Docker is a plus. Knowledge of Micronaut is welcome.""";

    private static final String ANSWER = """
            {"title":"Backend internship","company":"Example GmbH","location":"Berlin","language":"en",
             "requirements":[
               {"rawText":"Java","slug":"java","importance":"must"},
               {"rawText":"Spring Boot","slug":"spring-boot","importance":"must"},
               {"rawText":"Docker","slug":"docker","importance":"nice"},
               {"rawText":"Micronaut","slug":null,"importance":"nice"},
               {"rawText":"Kubernetes","slug":"kubernetes","importance":"must"}]}""";

    @DynamicPropertySource
    static void fakeApi(DynamicPropertyRegistry registry) {
        registry.add("proofpath.ai.provider", () -> "anthropic");
        registry.add("proofpath.ai.api-key", () -> "test-key");
        registry.add("proofpath.ai.base-url", CLAUDE::baseUrl);
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("delete from posting");
        jdbc.update("delete from ai_call_log");
        jdbc.update("delete from skill_evidence");
        jdbc.update("delete from skill_alias where source = 'user'");
        jdbc.update("update app_setting set value = '15'");
    }

    private static void answerWith(String text, String stopReason) {
        String escaped = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        CLAUDE.stubFor(post(urlEqualTo("/v1/messages")).willReturn(okJson("""
                {"id":"msg_1","type":"message","role":"assistant","model":"claude-haiku-5-5",
                 "content":[{"type":"text","text":"%s"}],"stop_reason":"%s","stop_sequence":null,
                 "usage":{"input_tokens":2000,"output_tokens":400}}""".formatted(escaped, stopReason))));
    }

    private static void sortWith(String text) {
        CLAUDE.stubFor(post(urlEqualTo("/v1/messages"))
                .withRequestBody(com.github.tomakehurst.wiremock.client.WireMock.containing("You sort phrases"))
                .willReturn(okJson("""
                        {"id":"msg_2","type":"message","role":"assistant","model":"claude-haiku-5-5",
                         "content":[{"type":"text","text":"%s"}],"stop_reason":"end_turn","stop_sequence":null,
                         "usage":{"input_tokens":200,"output_tokens":40}}""".formatted(text.replace("\"", "\\\"")))));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postTo(String url) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url);
    }

    private String savePosting() throws Exception {
        String json = "{\"text\":\"" + TEXT.replace("\n", "\\n") + "\"}";
        var body = send(postTo("/api/postings"), json).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private long loggedCalls() {
        return jdbc.queryForObject("select count(*) from ai_call_log", Long.class);
    }

    @Test
    void analysesOnceValidatesTheAnswerAndScoresIt() throws Exception {
        answerWith(ANSWER, "end_turn");
        sortWith("{\"items\":[{\"phrase\":\"Micronaut\",\"category\":\"none\"}]}");
        send(put("/api/skills/java/level"), "{\"level\":\"TESTED\"}").andExpect(status().isNoContent());
        String id = savePosting();

        send(postTo("/api/postings/" + id + "/analysis"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.title").value("Backend internship"))
                .andExpect(jsonPath("$.requirements.length()").value(4))
                .andExpect(jsonPath("$.droppedTerms[0]").value("Kubernetes"))
                .andExpect(jsonPath("$.summary.readiness.score").value(40))
                .andExpect(jsonPath("$.summary.readiness.unmapped").value(1));
        send(postTo("/api/postings/" + id + "/analysis"), "").andExpect(status().isOk());

        CLAUDE.verify(2, postRequestedFor(urlEqualTo("/v1/messages")).withHeader("Authorization", equalTo("Bearer test-key")));
        var sent = CLAUDE.getAllServeEvents().getLast().getRequest().getBodyAsString();
        assertThat(sent).contains("claude-haiku-5-5", "json_schema", "<posting>");
        assertThat(jdbc.queryForObject("select sum(cost_usd) from ai_call_log", java.math.BigDecimal.class))
                .isEqualByComparingTo("0.00044");
    }

    @Test
    void addsATechnicalTermTheCatalogLacksAndKeepsEditsWhenAnalysedAgain() throws Exception {
        answerWith(ANSWER, "end_turn");
        sortWith("{\"items\":[{\"phrase\":\"Micronaut\",\"category\":\"Tools\"}]}");
        String id = savePosting();

        send(postTo("/api/postings/" + id + "/analysis"), "")
                .andExpect(jsonPath("$.summary.readiness.unmapped").value(0));
        send(postTo("/api/postings/" + id + "/analysis?again=true"), "")
                .andExpect(jsonPath("$.requirements.length()").value(4));

        assertThat(jdbc.queryForObject("select category from skill where name = 'Micronaut'", String.class))
                .isEqualTo("Tools");
        assertThat(jdbc.queryForObject("select count(*) from skill where name = 'Micronaut'", Long.class))
                .isEqualTo(1);
        jdbc.update("delete from requirement");
        jdbc.update("delete from skill where name = 'Micronaut'");
    }

    @Test
    void theSameTextIsStoredOnce() throws Exception {
        String first = savePosting();

        assertThat(savePosting()).isEqualTo(first);
    }

    @Test
    void resolvingAnUnknownTermRemembersItsName() throws Exception {
        answerWith(ANSWER, "end_turn");
        String id = savePosting();
        var body = send(postTo("/api/postings/" + id + "/analysis"), "")
                .andReturn().getResponse().getContentAsString();
        String micronaut = JsonPath.<java.util.List<String>>read(body,
                "$.requirements[?(@.rawText == 'Micronaut')].id").getFirst();

        send(patch("/api/postings/" + id + "/requirements/" + micronaut), "{\"skillSlug\":\"spring\"}")
                .andExpect(jsonPath("$.summary.readiness.unmapped").value(0));

        assertThat(jdbc.queryForObject("select source from skill_alias where alias = 'micronaut'", String.class))
                .isEqualTo("user");
    }

    @Test
    void targetPostingsProduceGapsUntilTheSkillIsProven() throws Exception {
        answerWith(ANSWER, "end_turn");
        String id = savePosting();
        send(postTo("/api/postings/" + id + "/analysis"), "");
        send(put("/api/postings/" + id), "{\"title\":\"t\",\"company\":\"c\",\"status\":\"TARGET\"}");

        mvc.perform(get("/api/gaps"))
                .andExpect(jsonPath("$.skills.length()").value(3))
                .andExpect(jsonPath("$.skills[2].skillSlug").value("docker"));
        send(put("/api/skills/java/level"), "{\"level\":\"CLAIMED\"}");
        mvc.perform(get("/api/gaps")).andExpect(jsonPath("$.skills.length()").value(3));
        send(put("/api/skills/java/level"), "{\"level\":\"TESTED\"}");
        mvc.perform(get("/api/gaps")).andExpect(jsonPath("$.skills.length()").value(2));

        mvc.perform(delete("/api/postings/" + id).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void refusesACallThatWouldPassTheCap() throws Exception {
        answerWith(ANSWER, "end_turn");
        String id = savePosting();
        send(put("/api/ai/budget"), "{\"monthlyCapUsd\":0}").andExpect(status().isOk());

        send(postTo("/api/postings/" + id + "/analysis"), "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AI_BUDGET_REACHED"));

        assertThat(loggedCalls()).isZero();
    }

    @Test
    void retriesACutOffAnswerOnceAndLogsBothCalls() throws Exception {
        answerWith("{\"title\":", "max_tokens");
        String id = savePosting();

        send(postTo("/api/postings/" + id + "/analysis"), "").andExpect(jsonPath("$.code").value("AI_FAILED"));

        assertThat(loggedCalls()).isEqualTo(2);
        mvc.perform(get("/api/postings/" + id))
                .andExpect(jsonPath("$.text").isNotEmpty())
                .andExpect(jsonPath("$.summary.analysed").value(false));
    }

    @Test
    void doesNotRetryARefusal() throws Exception {
        answerWith("", "refusal");
        String id = savePosting();

        send(postTo("/api/postings/" + id + "/analysis"), "").andExpect(jsonPath("$.code").value("AI_REFUSED"));

        assertThat(loggedCalls()).isEqualTo(1);
    }

    @Test
    void reportsARejectedKey() throws Exception {
        CLAUDE.stubFor(post(urlEqualTo("/v1/messages")).willReturn(aResponse().withStatus(401)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"type\":\"error\",\"error\":{\"type\":\"authentication_error\",\"message\":\"no\"}}")));
        String id = savePosting();

        send(postTo("/api/postings/" + id + "/analysis"), "").andExpect(jsonPath("$.code").value("AI_KEY_INVALID"));
    }

    @Test
    void rejectsTextThatIsTooShort() throws Exception {
        send(postTo("/api/postings"), "{\"text\":\"Java\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }
}
