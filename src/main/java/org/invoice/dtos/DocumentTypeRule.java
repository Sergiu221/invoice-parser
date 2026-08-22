package org.invoice.dtos;

import java.util.regex.Pattern;

public record DocumentTypeRule(
    String name, Pattern filenamePattern, String subfolder, boolean required) {}
