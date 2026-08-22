package org.config;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

public record ScanConfig(
    Path root,
    Pattern monthFolderPattern,
    List<String> extraFolders,
    List<DocumentTypeRule> documentTypes,
    boolean strict) {

  public boolean isMonthFolder(String folderName) {
    return monthFolderPattern.matcher(folderName).matches();
  }

  public boolean isExtraFolder(String folderName) {
    return extraFolders.stream().anyMatch(n -> n.equalsIgnoreCase(folderName));
  }
}
