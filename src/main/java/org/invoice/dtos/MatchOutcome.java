package org.invoice.dtos;

public record MatchOutcome(
    String category, int transactionCount, int fileCount, boolean satisfied) {}
