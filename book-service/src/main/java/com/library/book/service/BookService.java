package com.library.book.service;

import com.library.book.dto.*;
import com.library.book.model.Book;
import com.library.book.repository.BookRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class BookService {

    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public BookResponse add(BookRequest r) {
        if (repository.existsByIsbn(r.isbn())) throw conflict("ISBN already exists");   // OCL: uniqueIsbn
        Book book = new Book();
        book.update(r.title(), r.author(), r.isbn(), r.category(), r.totalCopies(), r.publishedYear());
        return BookResponse.from(repository.save(book));
    }

    public List<BookResponse> getAll() {
        return repository.findByActiveTrue().stream().map(BookResponse::from).toList();
    }

    public BookResponse getById(Long id) {
        return BookResponse.from(find(id));
    }

    public BookResponse update(Long id, BookRequest r) {
        Book book = find(id);
        if (!book.getIsbn().equals(r.isbn()) && repository.existsByIsbn(r.isbn())) {
            throw conflict("ISBN already exists");
        }
        if (r.totalCopies() < book.getTotalCopies() - book.getAvailableCopies()) {   // OCL: validCopies
            throw conflict("Total copies cannot be less than borrowed copies");
        }
        book.update(r.title(), r.author(), r.isbn(), r.category(), r.totalCopies(), r.publishedYear());
        return BookResponse.from(book);
    }

    public void deactivate(Long id) {
        Book book = find(id);
        if (book.getAvailableCopies() < book.getTotalCopies()) {    // OCL: noBorrowedCopies
            throw conflict("Some copies are still borrowed");
        }
        book.deactivate();
    }

    public void borrowCopy(Long id) {
        Book book = find(id);
        if (!book.isActive() || book.getAvailableCopies() <= 0) {   // OCL: copyAvailable
            throw conflict("Book is not available");
        }
        book.borrowCopy();
    }

    public void returnCopy(Long id) {
        Book book = find(id);
        if (book.getAvailableCopies() >= book.getTotalCopies()) {
            throw conflict("All copies are already in the library");
        }
        book.returnCopy();
    }

    private Book find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
