package org.email;

import java.nio.file.Path;
import java.util.List;

public record EmailDraft(String subject, String body, List<Path> attachments) {}
