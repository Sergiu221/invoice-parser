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
 * Loads business-account transactions that are really personal spending (e.g. food bought on a
 * flight) and should be booked by the accountant as dividends, from a hand-edited YAML file. These
 * are excused from reconciliation and mentioned in the email draft with their note. The file is
 * optional.
 */
public class AsDividendLoader {

  private static final String STATUS = "as-dividend";

  @SuppressWarnings("unchecked")
  public static List<TransactionOverride> load(Path asDividendPath) throws IOException {
    if (!Files.exists(asDividendPath)) {
      return List.of();
    }

    List<Object> entries;
    try (InputStream in = Files.newInputStream(asDividendPath)) {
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
              (String) row.get("note")));
    }
    return overrides;
  }
}
