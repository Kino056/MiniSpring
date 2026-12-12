package edu.whu.minispring.library.workflow;

import edu.whu.minispring.core.annotation.Component;
import edu.whu.minispring.library.domain.Book;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** In-memory store of books; demo assembly seeds AVAILABLE / MAINTENANCE samples. */
@Component
public final class BookStore {

    private final Map<String, Book> books = new LinkedHashMap<>();

    public BookStore add(Book book) {
        Objects.requireNonNull(book, "book must not be null");
        books.put(book.bookId(), book);
        return this;
    }

    public Optional<Book> find(String bookId) {
        return Optional.ofNullable(books.get(bookId));
    }

    public Book require(String bookId) {
        return find(bookId).orElseThrow(
                () -> new IllegalArgumentException("Unknown book: " + bookId));
    }

    public List<Book> snapshot() {
        return List.copyOf(new ArrayList<>(books.values()));
    }
}
