package org.reconcile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.invoice.dtos.CategoryRule;
import org.invoice.dtos.ClassifiedTransaction;
import org.invoice.dtos.MatchOutcome;
import org.invoice.dtos.ScannedFile;
import org.invoice.dtos.Transaction;

/**
 * For each category that {@link CategoryRule#requiresMatch()}, checks whether its transactions are
 * backed by enough scanned files that month. Categories with no matching keyword (null category) or
 * that are exempt (dividends, taxes, allowance) are skipped entirely.
 */
public class ReconciliationChecker {

  public static List<MatchOutcome> check(
      List<ClassifiedTransaction> classified,
      List<ScannedFile> scannedFiles,
      List<CategoryRule> categoryRules,
      ReceiptMatcher matcher) {

    Set<String> exemptCategories =
        categoryRules.stream()
            .filter(rule -> !rule.requiresMatch())
            .map(CategoryRule::name)
            .collect(Collectors.toSet());

    Map<String, List<Transaction>> transactionsByCategory =
        classified.stream()
            .filter(c -> c.category() != null)
            .filter(c -> !exemptCategories.contains(c.category()))
            .collect(
                Collectors.groupingBy(
                    ClassifiedTransaction::category,
                    Collectors.mapping(ClassifiedTransaction::transaction, Collectors.toList())));

    Map<String, List<ScannedFile>> filesByCategory =
        scannedFiles.stream().collect(Collectors.groupingBy(ScannedFile::documentType));

    List<MatchOutcome> outcomes = new ArrayList<>();
    for (Map.Entry<String, List<Transaction>> entry : transactionsByCategory.entrySet()) {
      String category = entry.getKey();
      List<ScannedFile> files = filesByCategory.getOrDefault(category, List.of());
      outcomes.add(matcher.match(category, entry.getValue(), files));
    }

    return outcomes.stream().sorted(Comparator.comparing(MatchOutcome::category)).toList();
  }
}
