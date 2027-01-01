package com.cbchp.golden.export;

import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.GapStatus;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.store.GoldenRecordRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Builds the minimum-necessary CSV export from tenant-scoped golden records. */
@Service
public class CsvExportService {

    private static final String HEADER = "phone_number,first_name,last_name,preferred_language,open_gap_codes";

    private final GoldenRecordRepository goldenRecords;

    public CsvExportService(GoldenRecordRepository goldenRecords) {
        this.goldenRecords = goldenRecords;
    }

    public String export(String tenantId) {
        List<ExportRow> rows = goldenRecords.findAll(tenantId).stream()
                .filter(CsvExportService::eligible)
                .map(ExportRow::from)
                .sorted(Comparator.comparing(ExportRow::phoneNumber)
                        .thenComparing(row -> nullToEmpty(row.lastName()))
                        .thenComparing(row -> nullToEmpty(row.firstName())))
                .toList();

        return HEADER + "\r\n" + rows.stream()
                .map(ExportRow::toCsv)
                .collect(Collectors.joining("\r\n"));
    }

    private static boolean eligible(GoldenRecord record) {
        return record.consent() == Consent.GRANTED
                && !record.deceased()
                && record.phoneDigits() != null
                && !record.phoneDigits().isBlank()
                && record.gaps().stream().anyMatch(gap -> !gap.possiblyClosed());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private record ExportRow(String phoneNumber, String firstName, String lastName, String preferredLanguage,
                             List<String> openGapCodes) {

        private static ExportRow from(GoldenRecord record) {
            List<String> openGaps = record.gaps().stream()
                    .filter(gap -> !gap.possiblyClosed())
                    .map(GapStatus::code)
                    .toList();
            return new ExportRow(record.phoneDigits(), record.firstName(), record.lastName(),
                    record.preferredLanguage(), openGaps);
        }

        private String toCsv() {
            return String.join(",", csv(phoneNumber), csv(firstName), csv(lastName), csv(preferredLanguage),
                    csv(String.join(";", openGapCodes)));
        }

        private static String csv(String value) {
            String safe = value == null ? "" : value;
            int firstVisible = 0;
            while (firstVisible < safe.length() && Character.isWhitespace(safe.charAt(firstVisible))) {
                firstVisible++;
            }
            if (firstVisible < safe.length() && "=+-@".indexOf(safe.charAt(firstVisible)) >= 0) {
                safe = "'" + safe;
            }
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
    }
}
