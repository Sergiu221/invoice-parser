package org.invoice.dtos;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

public record ScanConfig(
    Path root,
    Pattern monthFolderPattern,
    List<String> extraFolders,
    List<DocumentTypeRule> documentTypes,
    boolean strict,
    List<CategoryRule> transactionCategories) {}
