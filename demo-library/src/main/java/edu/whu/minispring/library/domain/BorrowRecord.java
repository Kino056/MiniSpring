package edu.whu.minispring.library.domain;

import java.util.Objects;

/** A successful borrow record: borrower, book and the computed loan days. */
public record BorrowRecord(String borrowerId, String bookId, int loanDays) {

    public BorrowRecord {
        Objects.requireNonNull(borrowerId, "borrowerId must not be null");
        Objects.requireNonNull(bookId, "bookId must not be null");
        if (loanDays <= 0) {
            throw new IllegalArgumentException("loanDays must be positive");
        }
    }
}
