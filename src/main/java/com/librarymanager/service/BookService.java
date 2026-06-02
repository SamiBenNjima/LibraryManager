package com.librarymanager.service;

import com.librarymanager.dao.BookDao;
import com.librarymanager.model.Book;
import com.librarymanager.pattern.observer.LibraryEventPublisher;

import java.util.List;
import java.util.Optional;

public class BookService {

    private final BookDao bookDao;
    private final LibraryEventPublisher publisher;

    public BookService(BookDao bookDao, LibraryEventPublisher publisher) {
        this.bookDao = bookDao;
        this.publisher = publisher;
    }

    public void addBook(Book book) {
        bookDao.save(book);
        publisher.publishCatalogUpdated();
    }

    public void updateBook(Book book) {
        bookDao.update(book);
        publisher.publishCatalogUpdated();
    }

    public void deleteBook(int bookId) {
        bookDao.delete(bookId);
        publisher.publishCatalogUpdated();
    }

    public Optional<Book> findById(int id) {
        return bookDao.findById(id);
    }

    public List<Book> findAll() {
        return bookDao.findAll();
    }

    public List<Book> search(String query) {
        if (query == null || query.isBlank()) return bookDao.findAll();
        return bookDao.search(query.trim());
    }

    /** Nombre total de titres dans le catalogue. */
    public int countBooks() {
        return bookDao.findAll().size();
    }
}
