package org.config;

import java.util.List;
import java.util.regex.Pattern;

public record DocumentTypeRule(String name, Pattern filenamePattern, List<String> subfolderNames) {

  public boolean livesInSubfolder() {
    return !subfolderNames.isEmpty();
  }

  public boolean matchesSubfolder(String folderName) {
    return subfolderNames.stream().anyMatch(n -> n.equalsIgnoreCase(folderName));
  }

  public boolean matchesFilename(String fileName) {
    return filenamePattern.matcher(fileName).matches();
  }
}
