package com.cbchp.golden;

import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.GoldenRecordRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static com.cbchp.golden.TestData.ADMIN;
import static com.cbchp.golden.TestData.ALVAREZ;
import static com.cbchp.golden.TestData.GOMEZ;
import static com.cbchp.golden.TestData.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PrivacyAndAccessTest {

    @Autowired MockMvc mvc;
    @Autowired GoldenRecordRepository goldenRecords;
    @Autowired ObjectMapper mapper;

    @BeforeEach
    void load() throws Exception {
        TestData.ingestAll(mvc);
    }

    @Test
    void worklistHasOnlyConsentedLivingOwnMembersAndEachPhoneOnce() throws Exception {
        String body = mvc.perform(get("/v1/worklist").header("Authorization", ALVAREZ))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode entries = mapper.readTree(body);
        assertThat(entries.size()).isPositive();

        var phones = new HashSet<String>();
        List<GoldenRecord> listed = new ArrayList<>();
        for (JsonNode entry : entries) {
            assertThat(phones.add(entry.get("phone").asText())).as("phone listed once").isTrue();
            for (JsonNode member : entry.get("members")) {
                listed.add(goldenRecords.findById(TENANT, member.get("goldenId").asText()).orElseThrow());
                assertThat(member.has("careManager")).isFalse();
            }
        }
        assertThat(listed).allSatisfy(r -> {
            assertThat(r.consent()).isEqualTo(Consent.GRANTED);
            assertThat(r.deceased()).isFalse();
            assertThat(r.careManager()).isEqualTo("Alvarez R.");
        });
    }

    @Test
    void revokedMemberLooksNotFound() throws Exception {
        lookup(ALVAREZ, "SYN-M-653112").andExpect(status().isNotFound());   // Alvarez, consent revoked
    }

    @Test
    void otherCareManagersMemberLooksNotFound() throws Exception {
        lookup(ALVAREZ, "SYN-M-476157").andExpect(status().isOk());        // Alvarez, granted
        lookup(GOMEZ, "SYN-M-476157").andExpect(status().isNotFound());
    }

    @Test
    void rolesAndTokensAreEnforced() throws Exception {
        mvc.perform(get("/v1/worklist")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/worklist").header("Authorization", "Bearer wrong")).andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/ingest/members").header("Authorization", ALVAREZ)
                .contentType("application/json").content("{\"data\":[]}")).andExpect(status().isForbidden());
        mvc.perform(get("/v1/worklist").header("Authorization", ADMIN)).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
    }

    @Test
    void swaggerUiAndOpenApiSpecArePublic() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.security[0].bearerAuth").exists());
    }

    private org.springframework.test.web.servlet.ResultActions lookup(String token, String key) throws Exception {
        return mvc.perform(post("/v1/members/lookup").header("Authorization", token)
                .contentType("application/json").content("{\"memberKey\":\"" + key + "\"}"));
    }
}
