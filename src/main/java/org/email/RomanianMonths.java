package org.email;

public class RomanianMonths {

  private static final String[] NAMES = {
    "Ianuarie",
    "Februarie",
    "Martie",
    "Aprilie",
    "Mai",
    "Iunie",
    "Iulie",
    "August",
    "Septembrie",
    "Octombrie",
    "Noiembrie",
    "Decembrie"
  };

  /** monthArg is the "MM.YYYY" format used elsewhere in this app, e.g. "07.2026". */
  public static String name(String monthArg) {
    int monthNumber = Integer.parseInt(monthArg.substring(0, 2));
    return NAMES[monthNumber - 1];
  }
}
