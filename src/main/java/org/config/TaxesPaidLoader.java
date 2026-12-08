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
 * Loads transactions the accountant already knows about and doesn't need reported (e.g. their own
 * "Servicii Contabilitate" fee), from a hand-edited YAML file. These are skipped entirely, not just
 * excused from reconciliation. The file is optional: no file just means nothing is skipped.
 */
public class TaxesPaidLoader {

  private static final String STATUS = "taxes-paid";

  @SuppressWarnings("unchecked")
  public static List<TransactionOverride> load(Path taxesPaidPath) throws IOException {
    if (!Files.exists(taxesPaidPath)) {
      return List.of();
    }

    List<Object> entries;
    try (InputStream in = Files.newInputStream(taxesPaidPath)) {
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
