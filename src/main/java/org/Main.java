package org;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.config.ConfigLoader;
import org.config.DocumentTypeRule;
import org.config.ScanConfig;
import org.scan.FolderScanner;
import org.scan.ScanResult;
import org.scan.ScannedFile;

public class Main {
  static void main(String[] args) throws Exception {
    String configArg = "config.yml";
    String month = null;
    for (String arg : args) {
      if (arg.startsWith("--month=")) {
        month = arg.substring("--month=".length());
      } else if (arg.startsWith("--config=")) {
        configArg = arg.substring("--config=".length());
      } else {
        configArg = arg;
      }
    }

    ScanConfig config = ConfigLoader.load(Path.of(configArg));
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

    boolean hasStrictFailure = config.strict() && !result.unmatched().isEmpty();
    boolean hasMissingRequired = !missingRequired.isEmpty();

    if (hasStrictFailure) {
      result.unmatched().stream()
          .sorted(Comparator.comparing(Path::toString))
          .forEach(p -> System.err.println("ERROR: unexpected file or folder found: " + p));
    }
    if (hasMissingRequired) {
      missingRequired.forEach(name -> System.err.println("ERROR: missing required " + name));
    }
    if (hasStrictFailure || hasMissingRequired) {
      System.exit(1);
    }
  }
}
