package org.invoice.dtos;

import java.util.List;

public record CategoryRule(String name, List<String> keywords, boolean requiresMatch) {}
