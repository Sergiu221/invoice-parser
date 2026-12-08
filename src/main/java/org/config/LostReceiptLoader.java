package org.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.invoice.dtos.TransactionOverride;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads transactions that were paid from the business account but will never have a receipt (the
 * receipt was lost), from a hand-edited YAML file. The file is optional: a transaction with no
 * matching entry here just isn't excused from reconciliation.
 */
public class LostReceiptLoader {

  private static final String STATUS = "lost-receipt";

  @SuppressWarnings("unchecked")
  public static List<TransactionOverride> load(Path lostReceiptPath) throws IOException {
    if (!Files.exists(lostReceiptPath)) {
      return List.of();
    }

    List<Object> entries;
    try (InputStream in = Files.newInputStream(lostReceiptPath)) {
      entries = new Yaml().load(in);
    }
    if (entries == null) {
      return List.of();
    }

    List<TransactionOverride> overrides = new ArrayList<>();
    for (Object entry : entries) {
      Map<String, Object> row = (Map<String, Object>) entry;
      overrides.add(
          new TransactionOverride(
              LocalDate.parse((String) row.get("date")),
              new BigDecimal((String) row.get("amount")),
              (String) row.get("description"),
              STATUS,
              null));
    }
    return overrides;
  }
}
