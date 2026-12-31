package com.cbchp.golden.query;

import com.cbchp.golden.domain.Consent;
import com.cbchp.golden.domain.GoldenRecord;
import com.cbchp.golden.security.CallerContext;
import org.springframework.stereotype.Component;

/**
 * The only gate between golden records and agents. A record leaves the service only if the member has granted
 * consent, is not deceased, and is assigned to the caller's care manager. Everything else stays internal.
 */
@Component
public class PrivacyFilter {

    public boolean visibleTo(CallerContext caller, GoldenRecord record) {
        return record.tenantId().equals(caller.tenantId())
                && record.consent() == Consent.GRANTED
                && !record.deceased()
                && caller.careManager() != null
                && caller.careManager().equals(record.careManager());
    }
}
