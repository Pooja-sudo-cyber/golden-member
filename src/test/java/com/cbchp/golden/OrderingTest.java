package com.cbchp.golden;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static com.cbchp.golden.TestData.ALVAREZ;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Newest event time (in UTC) wins, regardless of arrival order. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderingTest {

    private static final String NOVEMBER = page("2026-11-20T10:00:00-06:00", "reached", "High");
    private static final String SEPTEMBER = page("2026-09-01T10:00:00Z", "voicemail", "Low");

    @Autowired MockMvc mvc;

    @Test
    void newerEventWinsWhenItArrivesFirst() throws Exception {
        TestData.ingestMembers(mvc, NOVEMBER);
        TestData.ingestMembers(mvc, SEPTEMBER);
        assertNovemberWins();
    }

    @Test
    void newerEventWinsWhenItArrivesLast() throws Exception {
        TestData.ingestMembers(mvc, SEPTEMBER);
        TestData.ingestMembers(mvc, NOVEMBER);
        assertNovemberWins();
    }

    private void assertNovemberWins() throws Exception {
        mvc.perform(post("/v1/members/lookup").header("Authorization", ALVAREZ)
                        .contentType("application/json").content("{\"memberKey\":\"SYN-T-000001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastContactAt").value("2026-11-20T16:00:00Z"))
                .andExpect(jsonPath("$.lastContactOutcome").value("reached"))
                .andExpect(jsonPath("$.riskLevel").value("High"));
    }

    private static String page(String lastContactAt, String outcome, String risk) {
        return """
                {"snapshot_date":"2026-12-22","data":[{
                  "member_key":"SYN-T-000001","first_name":"Test","last_name":"Member","sex":"F",
                  "birth_year":1960,"preferred_language":"en","phone":"(909) 555-9999",
                  "care_manager":"Alvarez R.","risk_level":"%s","open_gaps":["EED"],
                  "last_contact_at":"%s","last_contact_outcome":"%s",
                  "outreach_consent":"granted","deceased_date":null}]}
                """.formatted(risk, lastContactAt, outcome);
    }
}
