package edu.whu.minispring.library;

import edu.whu.minispring.library.domain.BorrowRecord;
import edu.whu.minispring.library.domain.BorrowRequest;

/** Business interface exposed to callers and used for JDK proxy access. */
public interface LibraryOperations {

    BorrowRecord borrow(BorrowRequest request);

    void returnBook(String bookId);
}
