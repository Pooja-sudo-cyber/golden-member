package com.cbchp.golden.query;

import com.cbchp.golden.cleaning.NameNormalizer;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.domain.RiskLevel;
import com.cbchp.golden.security.CallerContext;
import com.cbchp.golden.store.ClusterRepository;
import com.cbchp.golden.store.GoldenRecordRepository;
import com.cbchp.golden.web.BadRequestException;
import com.cbchp.golden.web.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** Lookup and search. Every result passes the privacy filter; hidden and missing members look the same. */
@Service
public class MemberQueryService {

    private static final String NOT_FOUND = "Member not found";

    private final ClusterRepository clusters;
    private final GoldenRecordRepository goldenRecords;
    private final PrivacyFilter privacyFilter;

    public MemberQueryService(ClusterRepository clusters, GoldenRecordRepository goldenRecords,
                              PrivacyFilter privacyFilter) {
        this.clusters = clusters;
        this.goldenRecords = goldenRecords;
        this.privacyFilter = privacyFilter;
    }

    public MemberView lookup(CallerContext caller, String memberKey) {
        String key = memberKey.trim().toUpperCase(Locale.ROOT);
        return clusters.goldenIdFor(caller.tenantId(), key)
                .flatMap(id -> goldenRecords.findById(caller.tenantId(), id))
                .filter(record -> privacyFilter.visibleTo(caller, record))
                .map(MemberView::of)
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    /** Golden record the caller may act on, or 404. */
    public GoldenRecord visibleRecord(CallerContext caller, String goldenId) {
        return goldenRecords.findById(caller.tenantId(), goldenId)
                .filter(record -> privacyFilter.visibleTo(caller, record))
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    public List<MemberView> search(CallerContext caller, SearchRequest request) {
        Optional<RiskLevel> risk = Optional.empty();
        if (request.riskLevel() != null && !request.riskLevel().isBlank()) {
            risk = Optional.of(RiskLevel.fromLabel(request.riskLevel())
                    .orElseThrow(() -> new BadRequestException("Unknown risk level")));
        }
        String nameKey = NameNormalizer.matchKey(request.name());
        String gap = request.gap() == null || request.gap().isBlank()
                ? null : request.gap().trim().toUpperCase(Locale.ROOT);
        Optional<RiskLevel> riskFilter = risk;

        return visible(caller)
                .filter(r -> nameKey == null || contains(r.firstName(), nameKey) || contains(r.lastName(), nameKey))
                .filter(r -> riskFilter.isEmpty() || riskFilter.get() == r.riskLevel())
                .filter(r -> gap == null || r.gaps().stream().anyMatch(g -> g.code().equals(gap)))
                .sorted(MemberPriority.ORDER)
                .map(MemberView::of)
                .toList();
    }

    Stream<GoldenRecord> visible(CallerContext caller) {
        return goldenRecords.findAll(caller.tenantId()).stream()
                .filter(record -> privacyFilter.visibleTo(caller, record));
    }

    private static boolean contains(String name, String key) {
        String nameKey = NameNormalizer.matchKey(name);
        return nameKey != null && nameKey.contains(key);
    }
}
