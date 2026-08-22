package org.invoice.dtos;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Transaction(
    LocalDate date, BigDecimal moneyOut, Currency currency, String description, String typeCode) {}
