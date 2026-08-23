package org.parse;

import java.util.List;
import org.invoice.dtos.CategoryRule;
import org.invoice.dtos.ClassifiedTransaction;
import org.invoice.dtos.Transaction;

public class TransactionClassifier {

  public static ClassifiedTransaction classify(Transaction transaction, List<CategoryRule> rules) {
    for (CategoryRule rule : rules) {
      if (matches(rule, transaction.description())) {
        return new ClassifiedTransaction(transaction, rule.name(), null);
      }
    }
    return new ClassifiedTransaction(transaction, null, null);
  }

  private static boolean matches(CategoryRule rule, String description) {
    String lower = description.toLowerCase();
    return rule.keywords().stream().anyMatch(keyword -> lower.contains(keyword.toLowerCase()));
  }
}
