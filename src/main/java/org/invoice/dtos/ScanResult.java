package org.invoice.dtos;

import java.nio.file.Path;
import java.util.List;

public record ScanResult(List<ScannedFile> matched, List<Path> unmatched) {}
