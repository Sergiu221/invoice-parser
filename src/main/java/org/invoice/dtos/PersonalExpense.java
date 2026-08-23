package org.invoice.dtos;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.enums.Currency;

/**
 * An expense paid from personal funds (card/cash) rather than the business account, recorded by
 * hand since it has no corresponding bank transaction. Still a real, deductible business expense
 * that needs a receipt and reimbursement to the owner.
 */
public record PersonalExpense(
    LocalDate date, BigDecimal amount, Currency currency, String category, String description) {

  public Transaction toTransaction() {
    return new Transaction(date, amount, currency, description, "PERSONAL");
  }
}
