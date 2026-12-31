package com.cbchp.golden.admin;

import com.cbchp.golden.domain.IngestRun;
import com.cbchp.golden.domain.MergeDecision;
import com.cbchp.golden.security.CurrentCaller;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.stream.Collectors;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

/** Minimal server-rendered status view: ingest runs, counts and merge IDs. No member data. */
@RestController
public class StatusController {

    private final StatusService statusService;

    public StatusController(StatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping(path = "/admin/status", produces = MediaType.TEXT_HTML_VALUE)
    public String statusHtml() {
        StatusService.Status s = statusService.status(CurrentCaller.get().tenantId());
        StringBuilder html = new StringBuilder("""
                <!doctype html><html><head><meta charset="utf-8"><title>Ingest status</title>
                <style>body{font-family:sans-serif;margin:2rem}table{border-collapse:collapse;margin-bottom:2rem}
                td,th{border:1px solid #ccc;padding:4px 8px;text-align:left}</style></head><body>
                <p><a href="/swagger-ui/index.html">Open API Explorer (Swagger UI)</a></p>
                """);
        html.append("<h1>Tenant ").append(htmlEscape(s.tenantId())).append("</h1>")
                .append("<table><tr><th>Source records</th><th>Golden records</th><th>Claims</th>")
                .append("<th>Pairs for review</th><th>Merges</th></tr><tr>")
                .append(td(s.sourceRecords())).append(td(s.goldenRecords())).append(td(s.claims()))
                .append(td(s.reviewPairs())).append(td(s.merges().size())).append("</tr></table>");

        html.append("<h2>Ingest runs (newest first)</h2><table><tr><th>Run</th><th>Kind</th><th>Started (UTC)</th>")
                .append("<th>Received</th><th>New</th><th>Duplicate</th><th>Rejected</th>")
                .append("<th>Reject reasons</th><th>Unknown fields</th></tr>");
        for (IngestRun run : s.runs()) {
            html.append("<tr>").append(td(run.runId())).append(td(run.kind())).append(td(run.startedAt()))
                    .append(td(run.received())).append(td(run.inserted())).append(td(run.duplicates()))
                    .append(td(run.rejected())).append(td(format(run.rejectReasons())))
                    .append(td(format(run.unknownFields()))).append("</tr>");
        }
        html.append("</table><h2>Merges</h2><table><tr><th>Merge ID</th><th>Golden ID</th><th>Rule</th>")
                .append("<th>Matched fields</th><th>Status</th><th>Created (UTC)</th></tr>");
        for (MergeDecision m : s.merges()) {
            html.append("<tr>").append(td(m.mergeId())).append(td(m.goldenId())).append(td(m.ruleVersion()))
                    .append(td(String.join(", ", m.matchedFields()))).append(td(m.status()))
                    .append(td(m.createdAt())).append("</tr>");
        }
        return html.append("</table></body></html>").toString();
    }

    private static String td(Object value) {
        return "<td>" + htmlEscape(String.valueOf(value)) + "</td>";
    }

    private static String format(Map<String, Integer> counts) {
        return counts.isEmpty() ? "-" : counts.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", "));
    }
}
