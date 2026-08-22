package org.scan;

import java.nio.file.Path;

public record ScannedFile(Path path, String documentType, String monthFolder) {}
