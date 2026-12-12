package com.library.book.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "books")
@Check(constraints = "available_copies >= 0 and available_copies <= total_copies")
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String author;
    @Column(nullable = false, unique = true)
    private String isbn;
    private String category;
    private int totalCopies;
    private int availableCopies;
    private int publishedYear;
    private boolean active = true;
    @Version
    private Long version;

    public void update(String title, String author, String isbn, String category, int total, int year) {
        int borrowed = totalCopies - availableCopies;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.category = category;
        this.totalCopies = total;
        this.availableCopies = total - borrowed;
        this.publishedYear = year;
    }

    public void borrowCopy() { availableCopies--; }
    public void returnCopy() { availableCopies++; }
    public void deactivate() { active = false; }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public String getCategory() { return category; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }
    public int getPublishedYear() { return publishedYear; }
    public boolean isActive() { return active; }
}
