package org;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.config.AsDividendLoader;
import org.config.ConfigLoader;
import org.config.LostReceiptLoader;
import org.config.PersonalExpenseLoader;
import org.config.TaxesPaidLoader;
import org.email.EmailDraft;
import org.email.EmailDraftBuilder;
import org.enums.Currency;
import org.invoice.dtos.ClassifiedTransaction;
import org.invoice.dtos.DocumentTypeRule;
import org.invoice.dtos.MatchOutcome;
import org.invoice.dtos.PersonalExpense;
import org.invoice.dtos.ScanConfig;
import org.invoice.dtos.ScanResult;
import org.invoice.dtos.ScannedFile;
import org.invoice.dtos.Transaction;
import org.invoice.dtos.TransactionOverride;
import org.parse.StatementParser;
import org.parse.TransactionClassifier;
import org.reconcile.CountReceiptMatcher;
import org.reconcile.ReconciliationChecker;
import org.scan.FolderScanner;

public class Main {
  private static final String LOST_RECEIPT = "lost-receipt";
  private static final String PAID_FROM_PERSONAL = "paid-from-personal";
  private static final String AS_DIVIDEND = "as-dividend";

  static void main(String[] args) throws Exception {
    String configArg = "config.yml";
    String month = null;
    String csvPath = null;
    String lostReceiptArg = "lost-receipt.yml";
    String personalExpensesArg = "paid-from-personal.yml";
    String taxesPaidArg = "taxes-paid.yml";
    String asDividendArg = "as-dividend.yml";
    String emailDraftPath = null;
    for (String arg : args) {
      if (arg.startsWith("--month=")) {
        month = arg.substring("--month=".length());
      } else if (arg.startsWith("--config=")) {
        configArg = arg.substring("--config=".length());
      } else if (arg.startsWith("--csv=")) {
        csvPath = arg.substring("--csv=".length());
      } else if (arg.startsWith("--lost-receipts=")) {
        lostReceiptArg = arg.substring("--lost-receipts=".length());
      } else if (arg.startsWith("--personal-expenses=")) {
        personalExpensesArg = arg.substring("--personal-expenses=".length());
      } else if (arg.startsWith("--taxes-paid=")) {
        taxesPaidArg = arg.substring("--taxes-paid=".length());
      } else if (arg.startsWith("--as-dividend=")) {
        asDividendArg = arg.substring("--as-dividend=".length());
      } else if (arg.startsWith("--email-draft=")) {
        emailDraftPath = arg.substring("--email-draft=".length());
      } else {
        configArg = arg;
      }
    }

    ScanConfig config = ConfigLoader.load(Path.of(configArg));
    List<TransactionOverride> lostReceipts = LostReceiptLoader.load(Path.of(lostReceiptArg));
    List<PersonalExpense> personalExpenses =
        PersonalExpenseLoader.load(Path.of(personalExpensesArg));
    if (month != null) {
      YearMonth targetMonth =
          YearMonth.of(
              Integer.parseInt(month.substring(3)), Integer.parseInt(month.substring(0, 2)));
      personalExpenses =
          personalExpenses.stream()
              .filter(e -> YearMonth.from(e.date()).equals(targetMonth))
              .toList();
    }
    List<TransactionOverride> taxesPaid = TaxesPaidLoader.load(Path.of(taxesPaidArg));
    List<TransactionOverride> asDividend = AsDividendLoader.load(Path.of(asDividendArg));
    List<TransactionOverride> manualOverrides =
        Stream.concat(lostReceipts.stream(), asDividend.stream()).toList();
    ScanResult result;
    try {
      result = month != null ? FolderScanner.scanMonth(config, month) : FolderScanner.scan(config);
    } catch (IllegalArgumentException e) {
      System.err.println(e.getMessage());
      System.exit(1);
      return;
    }

    if (month != null) {
      System.out.println("Scanning month: " + month);
    }

    Map<String, Long> countsByType =
        new TreeMap<>(
            result.matched().stream()
                .collect(Collectors.groupingBy(ScannedFile::documentType, Collectors.counting())));

    System.out.println("Matched files: " + result.matched().size());
    countsByType.forEach((type, count) -> System.out.println("  " + type + ": " + count));

    System.out.println("Unmatched entries: " + result.unmatched().size());
    result.unmatched().stream()
        .sorted(Comparator.comparing(Path::toString))
        .forEach(p -> System.out.println("  ? " + p));

    Set<String> matchedTypes =
        result.matched().stream().map(ScannedFile::documentType).collect(Collectors.toSet());
    var missingRequired =
        config.documentTypes().stream()
            .filter(DocumentTypeRule::required)
            .filter(rule -> !matchedTypes.contains(rule.name()))
            .map(
                rule ->
                    rule.subfolder() != null
                        ? "folder: " + rule.subfolder()
                        : "file: " + rule.name())
            .distinct()
            .sorted()
            .toList();

    System.out.println("Missing required: " + missingRequired.size());
    missingRequired.forEach(name -> System.out.println("  ! " + name));

    List<Transaction> transactions = new ArrayList<>();
    for (ScannedFile file : result.matched()) {
      Currency currency =
          switch (file.documentType()) {
            case "bank-statement-eur" -> Currency.EUR;
            case "bank-statement-ron" -> Currency.RON;
            default -> null;
          };
      if (currency != null) {
        transactions.addAll(StatementParser.parseMoneyOut(file.path(), currency));
      }
    }

    int parsedCount = transactions.size();
    transactions.removeIf(t -> taxesPaid.stream().anyMatch(o -> o.matches(t)));
    int skippedCount = parsedCount - transactions.size();
    if (skippedCount > 0) {
      System.out.println("Skipped (accountant already has these): " + skippedCount);
    }

    List<ClassifiedTransaction> classifiedFromStatements =
        transactions.stream()
            .map(t -> TransactionClassifier.classify(t, config.transactionCategories()))
            .map(c -> applyOverride(c, manualOverrides))
            .toList();

    List<ClassifiedTransaction> classifiedFromPersonal =
        personalExpenses.stream()
            .map(
                e -> new ClassifiedTransaction(e.toTransaction(), e.category(), PAID_FROM_PERSONAL))
            .toList();

    List<ClassifiedTransaction> classified =
        Stream.concat(classifiedFromStatements.stream(), classifiedFromPersonal.stream()).toList();

    System.out.println("Money-out transactions: " + classified.size());
    System.out.println("Date\tAmount\tCurrency\tCategory\tStatus\tDescription");
    classified.forEach(
        c ->
            System.out.println(
                c.transaction().date()
                    + "\t"
                    + c.transaction().moneyOut()
                    + "\t"
                    + c.transaction().currency()
                    + "\t"
                    + (c.category() != null ? c.category() : "UNCLASSIFIED")
                    + "\t"
                    + (c.status() != null ? c.status() : "")
                    + "\t"
                    + c.transaction().description()));

    List<ClassifiedTransaction> unclassified =
        classified.stream().filter(c -> c.category() == null).toList();
    System.out.println("Unclassified transactions (please review): " + unclassified.size());
    System.out.println("Date\tAmount\tCurrency\tDescription");
    unclassified.forEach(
        c ->
            System.out.println(
                c.transaction().date()
                    + "\t"
                    + c.transaction().moneyOut()
                    + "\t"
                    + c.transaction().currency()
                    + "\t"
                    + c.transaction().description()));

    if (csvPath != null) {
      writeCsv(Path.of(csvPath), classified);
      System.out.println("Wrote CSV: " + csvPath);
    }

    List<ClassifiedTransaction> excused =
        classified.stream().filter(c -> LOST_RECEIPT.equals(c.status())).toList();
    if (!excused.isEmpty()) {
      System.out.println("Excused from reconciliation (lost receipt): " + excused.size());
      excused.forEach(c -> System.out.println("  " + describe(c)));
    }

    List<ClassifiedTransaction> owedToYou =
        classified.stream().filter(c -> PAID_FROM_PERSONAL.equals(c.status())).toList();
    if (!owedToYou.isEmpty()) {
      System.out.println("Owed to you (paid from personal funds): " + owedToYou.size());
      owedToYou.forEach(c -> System.out.println("  " + describe(c)));
    }

    List<ClassifiedTransaction> toBookAsDividend =
        classified.stream().filter(c -> AS_DIVIDEND.equals(c.status())).toList();
    if (!toBookAsDividend.isEmpty()) {
      System.out.println("To be booked as dividend: " + toBookAsDividend.size());
      toBookAsDividend.forEach(c -> System.out.println("  " + describe(c)));
    }

    List<ClassifiedTransaction> reconciliationInput =
        classified.stream()
            .filter(c -> !LOST_RECEIPT.equals(c.status()) && !AS_DIVIDEND.equals(c.status()))
            .toList();
    List<MatchOutcome> reconciliation =
        ReconciliationChecker.check(
            reconciliationInput,
            result.matched(),
            config.transactionCategories(),
            new CountReceiptMatcher());

    Map<String, List<ClassifiedTransaction>> classifiedByCategory =
        reconciliationInput.stream()
            .filter(c -> c.category() != null)
            .collect(Collectors.groupingBy(ClassifiedTransaction::category));

    System.out.println("Reconciliation:");
    reconciliation.forEach(
        o -> {
          System.out.println(
              "  "
                  + (o.satisfied() ? "OK  " : "MISSING ")
                  + o.category()
                  + ": "
                  + o.transactionCount()
                  + " transaction(s), "
                  + o.fileCount()
                  + " file(s)");
          if (!o.satisfied()) {
            classifiedByCategory
                .getOrDefault(o.category(), List.of())
                .forEach(c -> System.out.println("      " + describe(c)));
          }
        });

    List<MatchOutcome> unsatisfiedReconciliation =
        reconciliation.stream().filter(o -> !o.satisfied()).toList();

    boolean hasStrictFailure = config.strict() && !result.unmatched().isEmpty();
    boolean hasMissingRequired = !missingRequired.isEmpty();
    boolean hasUnreconciled = !unsatisfiedReconciliation.isEmpty();

    if (hasStrictFailure) {
      result.unmatched().stream()
          .sorted(Comparator.comparing(Path::toString))
          .forEach(p -> System.err.println("ERROR: unexpected file or folder found: " + p));
    }
    if (hasMissingRequired) {
      missingRequired.forEach(name -> System.err.println("ERROR: missing required " + name));
    }
    if (hasUnreconciled) {
      unsatisfiedReconciliation.forEach(
          o -> {
            System.err.println(
                "ERROR: "
                    + o.category()
                    + " has "
                    + o.transactionCount()
                    + " transaction(s) but only "
                    + o.fileCount()
                    + " file(s)");
            classifiedByCategory
                .getOrDefault(o.category(), List.of())
                .forEach(c -> System.err.println("    " + describe(c)));
          });
    }
    if (hasStrictFailure || hasMissingRequired || hasUnreconciled) {
      System.exit(1);
    }

    if (emailDraftPath != null) {
      if (month == null) {
        System.err.println("ERROR: --email-draft requires --month=");
        System.exit(1);
      }
      EmailDraft draft =
          EmailDraftBuilder.build(month, excused, owedToYou, toBookAsDividend, result.matched());
      writeEmailDraft(Path.of(emailDraftPath), draft);
      System.out.println("Wrote email draft: " + emailDraftPath);
    }
  }

  private static void writeEmailDraft(Path path, EmailDraft draft) throws IOException {
    StringBuilder out = new StringBuilder();
    out.append("Subject: ").append(draft.subject()).append("\n\n");
    out.append(draft.body()).append("\n\n");
    out.append("Attachments:\n");
    draft.attachments().forEach(p -> out.append("  ").append(p).append("\n"));
    Files.writeString(path, out.toString(), StandardCharsets.UTF_8);
  }

  private static ClassifiedTransaction applyOverride(
      ClassifiedTransaction classified, List<TransactionOverride> overrides) {
    return overrides.stream()
        .filter(o -> o.matches(classified.transaction()))
        .findFirst()
        .map(classified::withOverride)
        .orElse(classified);
  }

  private static String describe(ClassifiedTransaction c) {
    return c.transaction().date()
        + "  "
        + c.transaction().moneyOut()
        + " "
        + c.transaction().currency()
        + "  "
        + c.transaction().description();
  }

  private static void writeCsv(Path path, List<ClassifiedTransaction> classified)
      throws IOException {
    StringBuilder csv = new StringBuilder();
    csv.append((char) 0xFEFF); // UTF-8 BOM so Sheets/Excel recognize the encoding
    csv.append("Date,Amount,Currency,Category,Status,Description\r\n");
    for (ClassifiedTransaction c : classified) {
      csv.append(csvField(c.transaction().date().toString())).append(',');
      csv.append(csvField(c.transaction().moneyOut().toString())).append(',');
      csv.append(csvField(c.transaction().currency().toString())).append(',');
      csv.append(csvField(c.category() != null ? c.category() : "UNCLASSIFIED")).append(',');
      csv.append(csvField(c.status() != null ? c.status() : "")).append(',');
      csv.append(csvField(c.transaction().description())).append("\r\n");
    }
    Files.writeString(path, csv.toString(), StandardCharsets.UTF_8);
  }

  private static String csvField(String value) {
    if (value.contains(",")
        || value.contains("\"")
        || value.contains("\n")
        || value.contains("\r")) {
      return "\"" + value.replace("\"", "\"\"") + "\"";
    }
    return value;
  }
}
