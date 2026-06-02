package com.librarymanager.dao;

import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.db.DatabaseInitializer;
import com.librarymanager.model.Book;
import org.junit.jupiter.api.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BookDao — SQLite in-memory")
class BookDaoTest {

    private static DatabaseConnection db;
    private BookDao bookDao;

    @BeforeAll
    static void initDb() {
        db = DatabaseConnection.getTestInstance("jdbc:sqlite::memory:");
        new DatabaseInitializer(db.getConnection()).initialize();
    }

    @BeforeEach
    void setUp() {
        bookDao = new BookDao(db);
        clearTable();
    }

    // ─── CRUD ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("save() → génère un ID auto-incrémenté")
    void save_generatesId() {
        Book book = new Book("Clean Code", "Martin", "123", "Tech", 2);
        bookDao.save(book);
        assertTrue(book.getId() > 0);
    }

    @Test
    @DisplayName("findById() → retrouve le livre sauvegardé")
    void findById_returnsBook() {
        Book book = new Book("1984", "Orwell", "456", "Littérature", 1);
        bookDao.save(book);
        Optional<Book> found = bookDao.findById(book.getId());
        assertTrue(found.isPresent());
        assertEquals("1984", found.get().getTitle());
    }

    @Test
    @DisplayName("findById() → Optional.empty() si ID inexistant")
    void findById_unknownId_returnsEmpty() {
        assertTrue(bookDao.findById(9999).isEmpty());
    }

    @Test
    @DisplayName("findAll() → retourne tous les livres triés par titre")
    void findAll_returnsSortedBooks() {
        bookDao.save(new Book("Z-Book", "Author", null, null, 1));
        bookDao.save(new Book("A-Book", "Author", null, null, 1));
        List<Book> books = bookDao.findAll();
        assertEquals(2, books.size());
        assertEquals("A-Book", books.get(0).getTitle());
    }

    @Test
    @DisplayName("update() → modifie les données en base")
    void update_changesData() {
        Book book = new Book("Original", "Author", null, null, 1);
        bookDao.save(book);
        book.setTitle("Updated");
        book.setAvailableCopies(0);
        bookDao.update(book);

        Book updated = bookDao.findById(book.getId()).orElseThrow();
        assertEquals("Updated", updated.getTitle());
        assertEquals(0, updated.getAvailableCopies());
    }

    @Test
    @DisplayName("delete() → supprime le livre")
    void delete_removesBook() {
        Book book = new Book("ToDelete", "Author", null, null, 1);
        bookDao.save(book);
        bookDao.delete(book.getId());
        assertTrue(bookDao.findById(book.getId()).isEmpty());
    }

    // ─── Recherche ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("search() par titre (insensible à la casse)")
    void search_byTitle_caseInsensitive() {
        bookDao.save(new Book("Clean Code", "Martin", null, null, 1));
        bookDao.save(new Book("Effective Java", "Bloch", null, null, 1));
        List<Book> results = bookDao.search("clean");
        assertEquals(1, results.size());
        assertEquals("Clean Code", results.get(0).getTitle());
    }

    @Test
    @DisplayName("search() par auteur")
    void search_byAuthor() {
        bookDao.save(new Book("Book A", "Robert Martin", null, null, 1));
        bookDao.save(new Book("Book B", "Kent Beck",     null, null, 1));
        assertEquals(1, bookDao.search("martin").size());
    }

    @Test
    @DisplayName("search() sans résultat → liste vide")
    void search_noMatch_returnsEmpty() {
        bookDao.save(new Book("Clean Code", "Martin", null, null, 1));
        assertTrue(bookDao.search("zzzzz").isEmpty());
    }

    // ─── Disponibilité ───────────────────────────────────────────────────────

    @Test
    @DisplayName("isAvailable() → false si availableCopies = 0")
    void isAvailable_false_whenNoCopies() {
        Book book = new Book("Dune", "Herbert", null, null, 1);
        book.setAvailableCopies(0);
        bookDao.save(book);
        Book saved = bookDao.findById(book.getId()).orElseThrow();
        assertFalse(saved.isAvailable());
    }

    // ─── Utilitaire ──────────────────────────────────────────────────────────

    private void clearTable() {
        try (var stmt = db.getConnection().createStatement()) {
            stmt.executeUpdate("DELETE FROM books");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
