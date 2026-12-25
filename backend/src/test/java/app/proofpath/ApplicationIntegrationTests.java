package app.proofpath;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationIntegrationTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsTheMonthlyCapSeededByTheMigration() throws Exception {
        mvc.perform(get("/api/ai/budget"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthlyCapUsd").value(15));
    }

    @Test
    void rejectsAForeignHostHeader() throws Exception {
        mvc.perform(get("http://attacker.example/api/ai/budget"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsAWriteWithoutACsrfToken() throws Exception {
        mvc.perform(post("/api/ai/budget")).andExpect(status().isForbidden());
        mvc.perform(post("/api/ai/budget").with(csrf())).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void sendsTheContentSecurityPolicy() throws Exception {
        mvc.perform(get("/api/ai/budget"))
                .andExpect(header().string("Content-Security-Policy",
                        org.hamcrest.Matchers.startsWith("default-src 'self'")));
    }

    @Test
    void servesTheSinglePageAppForClientRoutes() throws Exception {
        mvc.perform(get("/settings")).andExpect(forwardedUrl("/index.html"));
    }
}
