package com.yubi.pricing.model;

/**
 * Audit record emitted with every pricing response. Replaying the same
 * (term-sheet version + curve snapshot + settlement date + engine version) plus
 * the same input hash yields the same price bit-for-bit.
 */
public record AuditRecord(
        String engineVer,
        int termSheetVer,
        String snapshotHash,
        int elasticityVer,
        String inputHash,
        String settledOn
) {
}
