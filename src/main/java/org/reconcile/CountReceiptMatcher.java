package org.reconcile;

import java.util.List;
import org.invoice.dtos.MatchOutcome;
import org.invoice.dtos.ScannedFile;
import org.invoice.dtos.Transaction;

/**
 * Satisfied when there are at least as many files as transactions for a category. Doesn't pair a
 * specific transaction to a specific file — transaction dates (payment date) and receipt filename
 * dates (e.g. flight date) don't reliably line up, so this only checks quantity.
 */
public class CountReceiptMatcher implements ReceiptMatcher {

  @Override
  public MatchOutcome match(
      String category, List<Transaction> transactions, List<ScannedFile> files) {
    return new MatchOutcome(
        category, transactions.size(), files.size(), files.size() >= transactions.size());
  }
}
