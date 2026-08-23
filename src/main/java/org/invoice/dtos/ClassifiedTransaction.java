package org.invoice.dtos;

public record ClassifiedTransaction(Transaction transaction, String category, String status) {

  public ClassifiedTransaction withStatus(String status) {
    return new ClassifiedTransaction(transaction, category, status);
  }
}
