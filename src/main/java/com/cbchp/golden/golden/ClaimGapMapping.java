package com.cbchp.golden.golden;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Which claim codes may close which care gap. Only used to flag a gap as possibly closed, never to close it.
 * In the sample data only A1C-LAB relates to an open measure (GSD); FLU and AWV relate to none.
 */
@Component
public class ClaimGapMapping {

    private static final Map<String, String> CODE_TO_GAP = Map.of(
            "A1C-LAB", "GSD",
            "HBA1C", "GSD",
            "EYE-EXAM", "EED",
            "RETINAL-EXAM", "EED",
            "COLONOSCOPY", "COL-E",
            "FIT", "COL-E");

    public Optional<String> gapFor(String claimCode) {
        return Optional.ofNullable(CODE_TO_GAP.get(claimCode));
    }
}
