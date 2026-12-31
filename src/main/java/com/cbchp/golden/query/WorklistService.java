package com.cbchp.golden.query;

import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.security.CallerContext;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Call list for the care manager in the token. Members sharing a phone become one entry, so a care manager calls
 * a number only once. Entries rank by their highest-priority member.
 */
@Service
public class WorklistService {

    private final MemberQueryService queries;

    public WorklistService(MemberQueryService queries) {
        this.queries = queries;
    }

    public List<WorklistEntry> worklist(CallerContext caller) {
        List<GoldenRecord> ordered = queries.visible(caller).sorted(MemberPriority.ORDER).toList();

        // Insertion order = order of each group's best member, because input is already sorted.
        Map<String, List<GoldenRecord>> byPhone = new LinkedHashMap<>();
        for (GoldenRecord record : ordered) {
            String groupKey = record.phoneDigits() != null ? record.phoneDigits() : "no-phone:" + record.goldenId();
            byPhone.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(record);
        }

        List<WorklistEntry> entries = new ArrayList<>();
        int position = 1;
        for (List<GoldenRecord> group : byPhone.values()) {
            entries.add(new WorklistEntry(position++, group.get(0).phoneDisplay(),
                    group.stream().map(MemberView::of).toList()));
        }
        return entries;
    }
}
