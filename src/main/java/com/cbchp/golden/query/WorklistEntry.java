package com.cbchp.golden.query;

import java.util.List;

/** One call: a phone number and every visible member reachable on it, in priority order. */
public record WorklistEntry(int position, String phone, List<MemberView> members) {
}
