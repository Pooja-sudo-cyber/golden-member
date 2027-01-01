package com.cbchp.golden.export;

import com.cbchp.golden.security.CurrentCaller;
import io.swagger.v3.oas.annotations.Operation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/v1/exports")
public class CsvExportController {

    private static final Logger log = LoggerFactory.getLogger(CsvExportController.class);
    private static final MediaType CSV_UTF8 = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final CsvExportService exports;

    public CsvExportController(CsvExportService exports) {
        this.exports = exports;
    }

    @GetMapping(value = "/csv", produces = "text/csv")
    @Operation(description = "Available without a token to loopback clients in the demo profile. "
            + "The default profile requires an ADMIN bearer token.")
    public ResponseEntity<String> csvExport() {
        var caller = CurrentCaller.get();
        String csv = exports.export(caller.tenantId());
        log.info("audit event=csv_export_generated tenantId={} role={}", caller.tenantId(), caller.role());
        return ResponseEntity.ok()
                .contentType(CSV_UTF8)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"members.csv\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(csv);
    }
}
