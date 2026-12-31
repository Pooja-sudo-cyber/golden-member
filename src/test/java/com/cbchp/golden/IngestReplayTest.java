package com.cbchp.golden;

import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.ClaimRepository;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.GoldenRecordRepository;
import com.cbchp.golden.store.SourceRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashSet;

import static com.cbchp.golden.TestData.ADMIN;
import static com.cbchp.golden.TestData.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class IngestReplayTest {

    @Autowired MockMvc mvc;
    @Autowired SourceRecordRepository sourceRecords;
    @Autowired ClusterRepository clusters;
    @Autowired ClaimRepository claims;
    @Autowired GoldenRecordRepository goldenRecords;

    @Test
    void firstLoadBuildsExpectedCounts() throws Exception {
        TestData.ingestAll(mvc);

        assertThat(sourceRecords.count(TENANT)).isEqualTo(115);
        assertThat(clusters.goldenCount(TENANT)).isEqualTo(112);   // three nickname merges
        assertThat(claims.count(TENANT)).isEqualTo(4);
    }

    @Test
    void replayChangesNothing() throws Exception {
        TestData.ingestAll(mvc);
        var before = new HashSet<GoldenRecord>(goldenRecords.findAll(TENANT));

        mvc.perform(post("/v1/ingest/members").header("Authorization", ADMIN)
                        .contentType("application/json").content(TestData.file("members_page_1.json")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inserted").value(0))
                .andExpect(jsonPath("$.duplicates").value(50));
        TestData.ingestAll(mvc);

        assertThat(sourceRecords.count(TENANT)).isEqualTo(115);
        assertThat(clusters.goldenCount(TENANT)).isEqualTo(112);
        assertThat(claims.count(TENANT)).isEqualTo(4);
        assertThat(new HashSet<>(goldenRecords.findAll(TENANT))).isEqualTo(before);
    }

    @Test
    void invalidRecordIsRejectedAndCounted() throws Exception {
        String page = """
                {"snapshot_date":"2026-12-22","data":[{"first_name":"No","last_name":"Key"}]}
                """;
        mvc.perform(post("/v1/ingest/members").header("Authorization", ADMIN)
                        .contentType("application/json").content(page))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.rejectReasons.missing_member_key").value(1));
    }
}
