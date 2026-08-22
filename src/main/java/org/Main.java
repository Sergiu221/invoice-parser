package org;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.config.ConfigLoader;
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

    if (config.strict() && !result.unmatched().isEmpty()) {
      result.unmatched().stream()
          .sorted(Comparator.comparing(Path::toString))
          .forEach(p -> System.err.println("ERROR: unexpected file or folder found: " + p));
      System.exit(1);
    }
  }
}
