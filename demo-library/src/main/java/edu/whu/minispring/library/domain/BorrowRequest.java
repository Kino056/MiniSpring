package edu.whu.minispring.library.domain;

import java.util.Objects;

/** Borrow request: borrower identity, role category and book id. */
public record BorrowRequest(String borrowerId, BorrowerRole role, String bookId) {

    public BorrowRequest {
        Objects.requireNonNull(borrowerId, "borrowerId must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(bookId, "bookId must not be null");
        if (borrowerId.isBlank()) {
            throw new IllegalArgumentException("borrowerId must not be blank");
        }
        if (bookId.isBlank()) {
            throw new IllegalArgumentException("bookId must not be blank");
        }
    }
}
