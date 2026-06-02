package com.librarymanager.service;

import com.librarymanager.dao.BookDao;
import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.db.DatabaseInitializer;
import com.librarymanager.model.Book;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BookService — intégration SQLite in-memory")
class BookServiceTest {

    private static DatabaseConnection db;
    private BookService bookService;
    private final AtomicInteger notifyCount = new AtomicInteger(0);

    @BeforeAll
    static void initDb() {
        db = DatabaseConnection.getTestInstance("jdbc:sqlite::memory:");
        new DatabaseInitializer(db.getConnection()).initialize();
    }

    @BeforeEach
    void setUp() {
        clearTable();
        notifyCount.set(0);

        // Publisher qui compte les notifications
        LibraryEventPublisher publisher = new LibraryEventPublisher();
        publisher.subscribe(new com.librarymanager.pattern.observer.LibraryObserver() {
            public void onBorrowRegistered(com.librarymanager.pattern.observer.BorrowEvent e) {}
            public void onBookReturned(com.librarymanager.pattern.observer.BorrowEvent e) {}
            public void onCatalogUpdated() { notifyCount.incrementAndGet(); }
            public void onOverdueDetected(com.librarymanager.pattern.observer.BorrowEvent e) {}
        });

        bookService = new BookService(new BookDao(db), publisher);
    }

    @Test
    @DisplayName("addBook() → livre présent en base + observer notifié")
    void addBook_savesAndNotifies() {
        Book book = new Book("Clean Code", "Martin", "123", "Tech", 2);
        bookService.addBook(book);

        assertTrue(book.getId() > 0);
        assertEquals(1, bookService.countBooks());
        assertEquals(1, notifyCount.get());
    }

    @Test
    @DisplayName("updateBook() → données modifiées + observer notifié")
    void updateBook_changesDataAndNotifies() {
        Book book = new Book("Original", "Author", null, null, 1);
        bookService.addBook(book);
        notifyCount.set(0);

        book.setTitle("Updated");
        bookService.updateBook(book);

        assertEquals("Updated", bookService.findById(book.getId()).orElseThrow().getTitle());
        assertEquals(1, notifyCount.get());
    }

    @Test
    @DisplayName("deleteBook() → livre supprimé + observer notifié")
    void deleteBook_removesAndNotifies() {
        Book book = new Book("ToDelete", "Author", null, null, 1);
        bookService.addBook(book);
        int id = book.getId();
        notifyCount.set(0);

        bookService.deleteBook(id);

        assertTrue(bookService.findById(id).isEmpty());
        assertEquals(1, notifyCount.get());
    }

    @Test
    @DisplayName("search() avec query vide → retourne tous les livres")
    void search_emptyQuery_returnsAll() {
        bookService.addBook(new Book("Book A", "Author", null, null, 1));
        bookService.addBook(new Book("Book B", "Author", null, null, 1));
        assertEquals(2, bookService.search("").size());
        assertEquals(2, bookService.search(null).size());
    }

    @Test
    @DisplayName("search() par titre → filtre correctement")
    void search_byTitle_filtersCorrectly() {
        bookService.addBook(new Book("Clean Code", "Martin", null, null, 1));
        bookService.addBook(new Book("Effective Java", "Bloch", null, null, 1));

        List<Book> results = bookService.search("clean");
        assertEquals(1, results.size());
        assertEquals("Clean Code", results.get(0).getTitle());
    }

    @Test
    @DisplayName("findById() → Optional.empty() si ID inexistant")
    void findById_unknownId_returnsEmpty() {
        assertTrue(bookService.findById(9999).isEmpty());
    }

    @Test
    @DisplayName("countBooks() → compte exact")
    void countBooks_returnsCorrectCount() {
        assertEquals(0, bookService.countBooks());
        bookService.addBook(new Book("A", "B", null, null, 1));
        bookService.addBook(new Book("C", "D", null, null, 1));
        assertEquals(2, bookService.countBooks());
    }

    private void clearTable() {
        try (var stmt = db.getConnection().createStatement()) {
            stmt.executeUpdate("DELETE FROM books");
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
