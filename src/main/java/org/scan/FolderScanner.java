package org.scan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.config.DocumentTypeRule;
import org.config.ScanConfig;

public class FolderScanner {

  public static ScanResult scan(ScanConfig config) throws IOException {
    List<ScannedFile> matched = new ArrayList<>();
    List<Path> unmatched = new ArrayList<>();
    List<DocumentTypeRule> topLevelRules = topLevelRules(config);
    List<DocumentTypeRule> subfolderRules = subfolderRules(config);

    try (Stream<Path> entries = Files.list(config.root())) {
      List<Path> sorted = entries.sorted(Comparator.comparing(Path::getFileName)).toList();
      for (Path entry : sorted) {
        if (!Files.isDirectory(entry)) {
          continue;
        }
        String folderName = entry.getFileName().toString();
        if (config.isMonthFolder(folderName) || config.isExtraFolder(folderName)) {
          scanDocumentFolder(entry, folderName, topLevelRules, subfolderRules, matched, unmatched);
        }
      }
    }

    return new ScanResult(matched, unmatched);
  }

  /** Scans a single month folder (e.g. "05.2026"), skipping extra-folders like "facturi". */
  public static ScanResult scanMonth(ScanConfig config, String month) throws IOException {
    Path monthDir = config.root().resolve(month);
    if (!Files.isDirectory(monthDir)) {
      throw new IllegalArgumentException("No such month folder: " + month);
    }

    List<ScannedFile> matched = new ArrayList<>();
    List<Path> unmatched = new ArrayList<>();
    scanDocumentFolder(
        monthDir, month, topLevelRules(config), subfolderRules(config), matched, unmatched);
    return new ScanResult(matched, unmatched);
  }

  private static List<DocumentTypeRule> topLevelRules(ScanConfig config) {
    return config.documentTypes().stream().filter(r -> !r.livesInSubfolder()).toList();
  }

  private static List<DocumentTypeRule> subfolderRules(ScanConfig config) {
    return config.documentTypes().stream().filter(DocumentTypeRule::livesInSubfolder).toList();
  }

  private static void scanDocumentFolder(
      Path folder,
      String monthFolder,
      List<DocumentTypeRule> topLevelRules,
      List<DocumentTypeRule> subfolderRules,
      List<ScannedFile> matched,
      List<Path> unmatched)
      throws IOException {
    try (Stream<Path> entries = Files.list(folder)) {
      List<Path> sorted = entries.sorted(Comparator.comparing(Path::getFileName)).toList();
      for (Path entry : sorted) {
        if (Files.isDirectory(entry)) {
          scanSubfolder(entry, monthFolder, subfolderRules, matched, unmatched);
        } else {
          matchFile(entry, monthFolder, topLevelRules, matched, unmatched);
        }
      }
    }
  }

  private static void scanSubfolder(
      Path subfolder,
      String monthFolder,
      List<DocumentTypeRule> subfolderRules,
      List<ScannedFile> matched,
      List<Path> unmatched)
      throws IOException {
    String subfolderName = subfolder.getFileName().toString();
    List<DocumentTypeRule> applicableRules =
        subfolderRules.stream().filter(r -> r.matchesSubfolder(subfolderName)).toList();

    if (applicableRules.isEmpty()) {
      unmatched.add(subfolder);
      return;
    }

    try (Stream<Path> entries = Files.list(subfolder)) {
      List<Path> sorted = entries.sorted(Comparator.comparing(Path::getFileName)).toList();
      for (Path entry : sorted) {
        if (Files.isDirectory(entry)) {
          unmatched.add(entry);
        } else {
          matchFile(entry, monthFolder, applicableRules, matched, unmatched);
        }
      }
    }
  }

  private static void matchFile(
      Path file,
      String monthFolder,
      List<DocumentTypeRule> rules,
      List<ScannedFile> matched,
      List<Path> unmatched) {
    String fileName = file.getFileName().toString();
    for (DocumentTypeRule rule : rules) {
      if (rule.matchesFilename(fileName)) {
        matched.add(new ScannedFile(file, rule.name(), monthFolder));
        return;
      }
    }
    unmatched.add(file);
  }
}
