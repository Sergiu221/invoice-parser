package org.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.Yaml;

public class ConfigLoader {

  @SuppressWarnings("unchecked")
  public static ScanConfig load(Path configPath) throws IOException {
    Map<String, Object> root;
    try (InputStream in = Files.newInputStream(configPath)) {
      root = new Yaml().load(in);
    }

    Map<String, Object> scan = (Map<String, Object>) root.get("scan");
    Path scanRoot = Path.of((String) scan.get("root"));

    Map<String, Object> monthFolders = (Map<String, Object>) scan.get("month-folders");
    Pattern monthFolderPattern = Pattern.compile((String) monthFolders.get("pattern"));

    List<String> extraFolders = new ArrayList<>();
    Object extraFoldersRaw = scan.get("extra-folders");
    if (extraFoldersRaw instanceof List<?> list) {
      for (Object o : list) {
        extraFolders.add((String) o);
      }
    }

    Map<String, Object> documentTypesRaw =
        (Map<String, Object>) root.getOrDefault("document-types", new LinkedHashMap<>());
    List<DocumentTypeRule> documentTypes = new ArrayList<>();
    for (Map.Entry<String, Object> entry : documentTypesRaw.entrySet()) {
      Map<String, Object> rule = (Map<String, Object>) entry.getValue();
      Pattern filenamePattern = Pattern.compile((String) rule.get("filename-pattern"));

      List<String> subfolderNames = new ArrayList<>();
      Object subfolderNamesRaw = rule.get("subfolder-names");
      if (subfolderNamesRaw instanceof List<?> list) {
        for (Object o : list) {
          subfolderNames.add((String) o);
        }
      }

      documentTypes.add(new DocumentTypeRule(entry.getKey(), filenamePattern, subfolderNames));
    }

    boolean strict = (boolean) scan.getOrDefault("strict", true);

    return new ScanConfig(scanRoot, monthFolderPattern, extraFolders, documentTypes, strict);
  }
}
