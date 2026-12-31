package com.cbchp.golden.golden;

import com.cbchp.golden.cleaning.MemberCleaner;
import com.cbchp.golden.domain.CleanMember;
import com.cbchp.golden.domain.SourceRecord;
import com.cbchp.golden.store.SourceRecordRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Cleaned views of stored records, ordered by event time (UTC), then snapshot date, then arrival sequence. */
@Service
public class MemberSnapshotService {

    public static final Comparator<CleanMember> EVENT_ORDER = Comparator
            .comparing(CleanMember::eventTime)
            .thenComparing(CleanMember::snapshotDate, Comparator.nullsFirst(Comparator.<java.time.LocalDate>naturalOrder()))
            .thenComparingLong(CleanMember::sequence);

    private final SourceRecordRepository sourceRecords;
    private final MemberCleaner cleaner;

    public MemberSnapshotService(SourceRecordRepository sourceRecords, MemberCleaner cleaner) {
        this.sourceRecords = sourceRecords;
        this.cleaner = cleaner;
    }

    /** All cleaned rows for the keys, oldest event first. */
    public List<CleanMember> history(String tenantId, Collection<String> memberKeys) {
        List<SourceRecord> rows = sourceRecords.findByMemberKeys(tenantId, memberKeys);
        return rows.stream().map(cleaner::clean).sorted(EVENT_ORDER).toList();
    }

    /** The row with the newest event time for one key. */
    public Optional<CleanMember> latest(String tenantId, String memberKey) {
        List<CleanMember> history = history(tenantId, List.of(memberKey));
        return history.isEmpty() ? Optional.empty() : Optional.of(history.get(history.size() - 1));
    }

    public Set<String> knownKeys(String tenantId) {
        return sourceRecords.memberKeys(tenantId);
    }
}
