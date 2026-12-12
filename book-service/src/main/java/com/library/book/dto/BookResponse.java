package com.library.book.dto;

import com.library.book.model.Book;

public record BookResponse(Long id, String title, String author, String isbn, String category,
                           int totalCopies, int availableCopies, int publishedYear, boolean active) {

    public static BookResponse from(Book b) {
        return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCategory(),
                b.getTotalCopies(), b.getAvailableCopies(), b.getPublishedYear(), b.isActive());
    }
}
