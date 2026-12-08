package org.invoice.dtos;

/**
 * A transaction with its category and, optionally, a manual status (e.g. lost-receipt, as-dividend)
 * plus a free-text note explaining that status.
 */
public record ClassifiedTransaction(
    Transaction transaction, String category, String status, String note) {

  public ClassifiedTransaction(Transaction transaction, String category, String status) {
    this(transaction, category, status, null);
  }

  public ClassifiedTransaction withOverride(TransactionOverride override) {
    return new ClassifiedTransaction(transaction, category, override.status(), override.note());
  }
}
