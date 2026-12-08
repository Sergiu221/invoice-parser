package org.email;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.invoice.dtos.ClassifiedTransaction;
import org.invoice.dtos.ScannedFile;

/** Builds the monthly accountant email (Romanian) from reconciled run data. */
public class EmailDraftBuilder {

  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

  private static final Map<String, String> CATEGORY_LABELS =
      Map.of(
          "travel-airplane", "avion",
          "travel-bus", "transport",
          "travel-train", "transport",
          "travel-hotel", "hotel",
          "transport", "combustibil");

  public static EmailDraft build(
      String month,
      List<ClassifiedTransaction> lostReceipts,
      List<ClassifiedTransaction> paidFromPersonal,
      List<ClassifiedTransaction> asDividend,
      List<ScannedFile> matchedFiles) {

    String monthName = RomanianMonths.name(month);
    String subject = "Facturi si Costuri " + monthName;

    StringBuilder body = new StringBuilder();
    body.append("Buna ziua,\n");
    body.append("Atasez facturile și costurile pentru luna ").append(monthName).append(".\n");

    if (!lostReceipts.isEmpty() || !paidFromPersonal.isEmpty() || !asDividend.isEmpty()) {
      body.append("Mentiuni:\n");
      lostReceipts.forEach(c -> body.append("  am pierdut bonul pentru ").append(mentiune(c)));
      paidFromPersonal.forEach(
          c -> body.append("  am platit din contul personal pentru bonul ").append(mentiune(c)));
      asDividend.forEach(c -> body.append("  ").append(dividendMention(c)));
    }

    body.append("\nIntrebari:\n  \n\n");
    body.append("Multumiri,\n");
    body.append("Volocaru Sergiu-Adrian");

    List<java.nio.file.Path> attachments = matchedFiles.stream().map(ScannedFile::path).toList();

    return new EmailDraft(subject, body.toString(), attachments);
  }

  private static String dividendMention(ClassifiedTransaction c) {
    String label = CATEGORY_LABELS.getOrDefault(c.category(), c.category());
    return "plata "
        + label
        + " "
        + c.transaction().description()
        + " din data "
        + c.transaction().date().format(DATE_FORMAT)
        + " ("
        + c.transaction().moneyOut()
        + " "
        + c.transaction().currency()
        + ")"
        + (c.note() != null ? " este " + c.note() : "")
        + ", va rog sa o treceti ca dividend\n";
  }

  private static String mentiune(ClassifiedTransaction c) {
    String label = CATEGORY_LABELS.getOrDefault(c.category(), c.category());
    return label
        + " "
        + c.transaction().description()
        + " data "
        + c.transaction().date().format(DATE_FORMAT)
        + "\n";
  }
}
