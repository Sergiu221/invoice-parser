package org.reconcile;

import java.util.List;
import org.invoice.dtos.MatchOutcome;
import org.invoice.dtos.ScannedFile;
import org.invoice.dtos.Transaction;

/**
 * Decides whether a category's transactions are backed by enough supporting files. The current
 * implementation ({@link CountReceiptMatcher}) only compares counts; a future implementation could
 * pair each transaction to a specific file (e.g. by an amount extracted from the file itself)
 * without any change to how this is called.
 */
public interface ReceiptMatcher {
  MatchOutcome match(String category, List<Transaction> transactions, List<ScannedFile> files);
}
