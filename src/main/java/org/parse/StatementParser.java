package org.parse;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.invoice.dtos.Currency;
import org.invoice.dtos.Transaction;

/** Parses a Revolut Business account-statement PDF into its money-out transactions. */
public class StatementParser {

  // EXO (Exchange Out) is excluded: it's a currency move between the business's own
  // EUR/RON sub-accounts, not a real expense.
  private static final Set<String> MONEY_OUT_TYPES = Set.of("CAR", "MOS", "FEE", "ATM");

  private static final Pattern TRANSACTION_START =
      Pattern.compile("^(\\d{1,2} [A-Za-z]{3} \\d{4}) (CAR|MOS|MOA|MOR|EXI|EXO|ATM|FEE) (.*)$");

  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

  // Thousands-separator whitespace within an amount: a plain space or a non-breaking space.
  // Must not use \s here, since \s also matches newlines and would let the match span
  // unrelated lines (e.g. merging an account number with the real amount below it).
  private static final String SEP = " \\u00A0";

  private static Pattern amountPattern(Currency currency) {
    return switch (currency) {
      case EUR -> Pattern.compile("€[" + SEP + "]?\\d[\\d" + SEP + "]*\\.\\d{2}");
      case RON -> Pattern.compile("\\d[\\d" + SEP + "]*\\.\\d{2}[" + SEP + "]?RON");
    };
  }

  public static List<Transaction> parseMoneyOut(Path pdfPath, Currency currency)
      throws IOException {
    String text;
    try (var doc = Loader.loadPDF(pdfPath.toFile())) {
      text = new PDFTextStripper().getText(doc);
    }

    Pattern pattern = amountPattern(currency);
    List<Transaction> transactions = new ArrayList<>();
    String[] lines = text.split("\\r?\\n");

    int i = 0;
    while (i < lines.length && !lines[i].startsWith("Transaction types")) {
      Matcher start = TRANSACTION_START.matcher(lines[i]);
      if (!start.matches()) {
        i++;
        continue;
      }

      LocalDate date = LocalDate.parse(start.group(1), DATE_FORMAT);
      String typeCode = start.group(2);
      StringBuilder description = new StringBuilder(start.group(3).trim());
      StringBuilder block = new StringBuilder(lines[i]).append('\n');

      boolean descriptionOpen = true;
      int j = i + 1;
      while (j < lines.length
          && !TRANSACTION_START.matcher(lines[j]).matches()
          && !lines[j].startsWith("Transaction types")) {
        String line = lines[j];
        block.append(line).append('\n');
        if (descriptionOpen) {
          if (line.startsWith("ID:")
              || line.startsWith("FX rate")
              || line.startsWith("To account:")
              || line.startsWith("From account:")) {
            descriptionOpen = false;
          } else {
            description.append(' ').append(line.trim());
          }
        }
        j++;
      }

      if (MONEY_OUT_TYPES.contains(typeCode)) {
        Matcher amount = pattern.matcher(block);
        if (amount.find()) {
          transactions.add(
              new Transaction(
                  date,
                  parseAmount(amount.group()),
                  currency,
                  cleanDescription(description),
                  typeCode));
        }
      }

      i = j;
    }

    return transactions;
  }

  private static BigDecimal parseAmount(String raw) {
    return new BigDecimal(raw.replaceAll("[^0-9.]", ""));
  }

  // Replaces the bullet separator with a plain ASCII dash so it never mis-renders
  // depending on the console's active codepage.
  private static String cleanDescription(StringBuilder description) {
    return description.toString().trim().replace("•", "-");
  }
}
