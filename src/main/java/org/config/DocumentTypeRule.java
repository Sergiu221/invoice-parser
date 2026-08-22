package org.config;

import java.util.regex.Pattern;

public record DocumentTypeRule(
    String name, Pattern filenamePattern, String subfolder, boolean required) {

  public boolean livesInSubfolder() {
    return subfolder != null;
  }

  public boolean matchesSubfolder(String folderName) {
    return subfolder != null && subfolder.equalsIgnoreCase(folderName);
  }

  public boolean matchesFilename(String fileName) {
    return filenamePattern.matcher(fileName).matches();
  }
}
