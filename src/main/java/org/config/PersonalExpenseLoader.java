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
import org.enums.Currency;
import org.invoice.dtos.PersonalExpense;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads expenses paid from personal funds from a hand-edited YAML file. The file is optional: no
 * file just means no personal expenses that month.
 */
public class PersonalExpenseLoader {

  @SuppressWarnings("unchecked")
  public static List<PersonalExpense> load(Path personalExpensesPath) throws IOException {
    if (!Files.exists(personalExpensesPath)) {
      return List.of();
    }

    List<Object> entries;
    try (InputStream in = Files.newInputStream(personalExpensesPath)) {
      entries = new Yaml().load(in);
    }
    if (entries == null) {
      return List.of();
    }

    List<PersonalExpense> expenses = new ArrayList<>();
    for (Object entry : entries) {
      Map<String, Object> row = (Map<String, Object>) entry;
      expenses.add(
          new PersonalExpense(
              LocalDate.parse((String) row.get("date")),
              new BigDecimal((String) row.get("amount")),
              Currency.valueOf((String) row.get("currency")),
              (String) row.get("category"),
              (String) row.get("description")));
    }
    return expenses;
  }
}
