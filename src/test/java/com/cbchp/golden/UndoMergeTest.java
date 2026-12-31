package com.cbchp.golden;

import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.domain.MergeStatus;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.GoldenRecordRepository;
import com.cbchp.golden.store.MergeDecisionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static com.cbchp.golden.TestData.ADMIN;
import static com.cbchp.golden.TestData.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UndoMergeTest {

    private static final String KEEPER = "SYN-M-311972";   // "Ray": sorts first, keeps the golden ID
    private static final String MOVER = "SYN-M-658373";    // "Raymond": moves to a new golden ID

    @Autowired MockMvc mvc;
    @Autowired MergeDecisionRepository merges;
    @Autowired ClusterRepository clusters;
    @Autowired GoldenRecordRepository goldenRecords;

    @Test
    void undoSplitsRebuildsAndBlocksReMerge() throws Exception {
        TestData.ingestAll(mvc);
        MergeDecision merge = merges.findAll(TENANT).stream()
                .filter(m -> m.memberKeys().equals(List.of(KEEPER, MOVER)))
                .findFirst().orElseThrow();
        assertThat(clusters.goldenIdFor(TENANT, KEEPER)).isEqualTo(clusters.goldenIdFor(TENANT, MOVER));

        mvc.perform(post("/v1/merges/{id}/undo", merge.mergeId()).header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVERSED"))
                .andExpect(jsonPath("$.keptGoldenId").value(merge.goldenId()));

        String kept = clusters.goldenIdFor(TENANT, KEEPER).orElseThrow();
        String moved = clusters.goldenIdFor(TENANT, MOVER).orElseThrow();
        assertThat(kept).isEqualTo(merge.goldenId()).isNotEqualTo(moved);
        assertThat(goldenRecords.findById(TENANT, kept).orElseThrow().memberKeys()).containsExactly(KEEPER);
        assertThat(goldenRecords.findById(TENANT, moved).orElseThrow().memberKeys()).containsExactly(MOVER);
        assertThat(clusters.goldenCount(TENANT)).isEqualTo(113);

        // Replay must not re-merge, and undo again is a no-op.
        TestData.ingestAll(mvc);
        assertThat(clusters.goldenIdFor(TENANT, MOVER)).contains(moved);
        mvc.perform(post("/v1/merges/{id}/undo", merge.mergeId()).header("Authorization", ADMIN))
                .andExpect(status().isOk());
        assertThat(clusters.goldenCount(TENANT)).isEqualTo(113);
        assertThat(merges.findById(TENANT, merge.mergeId()).orElseThrow().status()).isEqualTo(MergeStatus.REVERSED);
    }
}
