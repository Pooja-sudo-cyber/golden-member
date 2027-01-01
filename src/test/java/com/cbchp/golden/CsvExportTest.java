package com.cbchp.golden;

import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.GapStatus;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.GoldenRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;

import static com.cbchp.golden.TestData.ADMIN;
import static com.cbchp.golden.TestData.ALVAREZ;
import static com.cbchp.golden.TestData.TENANT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@ExtendWith(OutputCaptureExtension.class)
class CsvExportTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    GoldenRecordRepository goldenRecords;

    @BeforeEach
    void seedGoldenRecords() {
        goldenRecords.save(record("eligible", Consent.GRANTED, false, "15550000001",
                List.of(GapStatus.open("A1"), new GapStatus("B2", true, "CLM1", null))));
        goldenRecords.save(record("revoked", Consent.REVOKED, false, "15550000002",
                List.of(GapStatus.open("A1"))));
        goldenRecords.save(record("unknown-consent", Consent.UNKNOWN, false, "15550000003",
                List.of(GapStatus.open("A1"))));
        goldenRecords.save(record("deceased", Consent.GRANTED, true, "15550000004",
                List.of(GapStatus.open("A1"))));
        goldenRecords.save(record("no-phone", Consent.GRANTED, false, null,
                List.of(GapStatus.open("A1"))));
        goldenRecords.save(record("no-active-gap", Consent.GRANTED, false, "15550000006",
                List.of(new GapStatus("B2", true, "CLM1", null))));
    }

    @Test
    void exportsOnlyNecessaryFieldsFromEligibleGoldenRecords() throws Exception {
        var result = mvc.perform(get("/v1/exports/csv")
                        .header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"members.csv\""))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn();

        assertThat(result.getResponse().getContentType()).startsWith("text/csv");
        assertThat(result.getResponse().getContentAsString())
                .isEqualTo("phone_number,first_name,last_name,preferred_language,open_gap_codes\r\n"
                        + "\"15550000001\",\"First eligible\",\"Last eligible\",\"en\",\"A1\"");
    }

    @Test
    void exportRequiresAdminAuthentication() throws Exception {
        mvc.perform(get("/v1/exports/csv"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/exports/csv").header("Authorization", ALVAREZ))
                .andExpect(status().isForbidden());
    }

    @Test
    void csvQuotesFieldsAndNeutralizesSpreadsheetFormulas() throws Exception {
        goldenRecords.save(new GoldenRecord("quoted", TENANT, List.of("source-quoted"), "=formula",
                "Name, \"Quoted\"", "en", "15550000000", "15550000000", "Alvarez R.", null,
                List.of(GapStatus.open("A1")), null, null, Consent.GRANTED, false, 1));

        var result = mvc.perform(get("/v1/exports/csv")
                        .header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getContentAsString())
                .contains("\"15550000000\",\"'=formula\",\"Name, \"\"Quoted\"\"\",\"en\",\"A1\"");
    }

    @Test
    void auditLogContainsNoExportedMemberData(CapturedOutput output) throws Exception {
        goldenRecords.save(new GoldenRecord("audit-test", TENANT, List.of("source-audit-test"),
                "PHI_TEST_NAME", "PHI_TEST_LAST_NAME", "en", "19998887777", "19998887777",
                "Alvarez R.", null, List.of(GapStatus.open("PHI_TEST_GAP")), null, null,
                Consent.GRANTED, false, 1));

        mvc.perform(get("/v1/exports/csv").header("Authorization", ADMIN))
                .andExpect(status().isOk());

        assertThat(output)
                .contains("audit event=csv_export_generated tenantId=cbchp role=ADMIN")
                .doesNotContain("19998887777", "PHI_TEST_NAME", "PHI_TEST_LAST_NAME", "PHI_TEST_GAP");
    }

    private static GoldenRecord record(String id, Consent consent, boolean deceased, String phone,
                                       List<GapStatus> gaps) {
        return new GoldenRecord(id, TENANT, List.of("source-" + id), "First " + id, "Last " + id, "en",
                phone, phone, "Alvarez R.", null, gaps, null, null, consent, deceased, 1);
    }
}
