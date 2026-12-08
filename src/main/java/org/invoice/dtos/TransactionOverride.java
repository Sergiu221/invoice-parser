package org.invoice.dtos;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A manually recorded status for a specific transaction (e.g. lost-receipt, as-dividend), matched
 * against a parsed {@link Transaction} by date, amount and description. {@code note} is an optional
 * free-text explanation (may be null).
 */
public record TransactionOverride(
    LocalDate date, BigDecimal amount, String description, String status, String note) {

  public boolean matches(Transaction transaction) {
    return date.equals(transaction.date())
        && amount.compareTo(transaction.moneyOut()) == 0
        && description.equals(transaction.description());
  }
}
