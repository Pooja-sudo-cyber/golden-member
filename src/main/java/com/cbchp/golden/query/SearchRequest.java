package com.cbchp.golden.query;

/** All filters optional and combined with AND. Name matches first or last name, case-insensitive substring. */
public record SearchRequest(String name, String riskLevel, String gap) {
}
