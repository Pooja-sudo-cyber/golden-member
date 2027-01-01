package com.cbchp.golden;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DemoProfileAccessTest {

    @Autowired
    MockMvc mvc;

    @Test
    void browserRootRedirectsToStatusWithoutBearerToken() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/admin/status"));
        mvc.perform(get("/admin/status"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"));
    }

    @Test
    void careManagerEndpointsWorkWithoutBearerToken() throws Exception {
        mvc.perform(get("/v1/worklist"))
                .andExpect(status().isOk());
    }

    @Test
    void memberIngestWorksWithoutBearerToken() throws Exception {
        mvc.perform(post("/v1/ingest/members")
                        .contentType("application/json")
                        .content("{\"data\":[]}"))
                .andExpect(status().isOk());
    }

    @Test
    void allApiRoutesAreReachableWithoutBearerTokenInDemo() throws Exception {
        mvc.perform(post("/v1/ingest/claims")
                        .contentType("application/json")
                        .content("{\"data\":[]}"))
                .andExpect(status().isOk());
        mvc.perform(post("/v1/members/search")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isOk());
        mvc.perform(post("/v1/members/lookup")
                        .contentType("application/json")
                        .content("{\"memberKey\":\"UNKNOWN-MEMBER\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/v1/members/unknown-golden-id/outcomes")
                        .contentType("application/json")
                        .content("{\"result\":\"reached\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/v1/merges/unknown-merge-id/undo"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk());
    }

    @Test
    void csvExportWorksWithoutTokenOnLoopbackInDemo() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/exports/csv'].get").exists());
        mvc.perform(get("/v1/exports/csv"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.startsWith(
                        "phone_number,first_name,last_name,preferred_language,open_gap_codes")));
        mvc.perform(get("/v1/exports/csv").with(request -> {
                    request.setRemoteAddr("192.0.2.10");
                    return request;
                }))
                .andExpect(status().isForbidden());
    }

    @Test
    void demoProfileRejectsNonLoopbackClients() throws Exception {
        mvc.perform(get("/admin/status").with(request -> {
                    request.setRemoteAddr("192.0.2.10");
                    return request;
                }))
                .andExpect(status().isForbidden());
    }

    @Test
    void swaggerUiAndOpenApiSpecAreAvailableWithoutBearerToken() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.security").doesNotExist())
                .andExpect(jsonPath("$.components.securitySchemes").doesNotExist());
    }
}
