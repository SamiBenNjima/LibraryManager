package com.librarymanager.service;

import com.librarymanager.dao.BookDao;
import com.librarymanager.dao.BorrowDao;
import com.librarymanager.dao.MemberDao;
import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.db.DatabaseInitializer;
import com.librarymanager.exception.MemberSuspendedException;
import com.librarymanager.exception.NoAvailableCopyException;
import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;
import com.librarymanager.model.MemberStatus;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.pattern.strategy.FixedPenaltyStrategy;
import com.librarymanager.pattern.strategy.NoPenaltyStrategy;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BorrowService — intégration SQLite in-memory")
class BorrowServiceTest {

    private static DatabaseConnection db;
    private BookDao       bookDao;
    private MemberDao     memberDao;
    private BorrowDao     borrowDao;
    private BorrowService borrowService;
    private MemberService memberService;

    private Book   availableBook;
    private Book   unavailableBook;
    private Member activeMember;
    private Member suspendedMember;

    @BeforeAll
    static void initDb() {
        db = DatabaseConnection.getTestInstance("jdbc:sqlite::memory:");
        new DatabaseInitializer(db.getConnection()).initialize();
    }

    @BeforeEach
    void setUp() {
        clearTables();
        bookDao       = new BookDao(db);
        memberDao     = new MemberDao(db);
        borrowDao     = new BorrowDao(db);
        memberService = new MemberService(memberDao, borrowDao);
        borrowService = new BorrowService(borrowDao, bookDao, memberService,
                new LibraryEventPublisher());
        borrowService.setPenaltyStrategy(new FixedPenaltyStrategy(0.5));

        // Fixtures
        availableBook = new Book("Clean Code", "Martin", "ISBN-1", "Tech", 2);
        bookDao.save(availableBook);

        unavailableBook = new Book("Dune", "Herbert", "ISBN-2", "SF", 1);
        unavailableBook.setAvailableCopies(0);
        bookDao.save(unavailableBook);

        activeMember = new Member("Alice", "Dupont", "alice@test.com");
        memberDao.save(activeMember);

        suspendedMember = new Member("Bob", "Martin", "bob@test.com");
        suspendedMember.setStatus(MemberStatus.SUSPENDED);
        memberDao.save(suspendedMember);
    }

    // ─── borrowBook ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("borrowBook() → succès si livre disponible et membre actif")
    void borrowBook_success() {
        boolean result = borrowService.borrowBook(availableBook.getId(), activeMember.getId());

        assertTrue(result);
        Book updated = bookDao.findById(availableBook.getId()).orElseThrow();
        assertEquals(1, updated.getAvailableCopies()); // décrémenté de 2 à 1
        assertEquals(1, borrowDao.findAll().size());
    }

    @Test
    @DisplayName("borrowBook() → NoAvailableCopyException si aucun exemplaire")
    void borrowBook_noAvailableCopy_throwsException() {
        assertThrows(NoAvailableCopyException.class,
                () -> borrowService.borrowBook(unavailableBook.getId(), activeMember.getId()));
        assertTrue(borrowDao.findAll().isEmpty());
    }

    @Test
    @DisplayName("borrowBook() → MemberSuspendedException si membre suspendu")
    void borrowBook_suspendedMember_throwsException() {
        assertThrows(MemberSuspendedException.class,
                () -> borrowService.borrowBook(availableBook.getId(), suspendedMember.getId()));

        // Stock inchangé
        Book updated = bookDao.findById(availableBook.getId()).orElseThrow();
        assertEquals(2, updated.getAvailableCopies());
        assertTrue(borrowDao.findAll().isEmpty());
    }

    @Test
    @DisplayName("borrowBook() → IllegalArgumentException si livre introuvable")
    void borrowBook_bookNotFound_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> borrowService.borrowBook(9999, activeMember.getId()));
    }

    // ─── returnBook ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("returnBook() → retour dans les délais, pénalité = 0")
    void returnBook_onTime_noPenalty() {
        borrowService.borrowBook(availableBook.getId(), activeMember.getId());
        Borrow borrow = borrowDao.findAll().get(0);

        borrowService.returnBook(borrow.getId());

        Borrow updated = borrowDao.findById(borrow.getId()).orElseThrow();
        assertNotNull(updated.getReturnDate());
        assertEquals(0.0, updated.getPenalty());

        // Stock récupéré
        assertEquals(2, bookDao.findById(availableBook.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    @DisplayName("returnBook() → retard de 6 jours → pénalité 3.00 €")
    void returnBook_overdue_penaltyCalculated() {
        // Créer manuellement un emprunt en retard
        Borrow overdueBorrow = new Borrow(
                availableBook, activeMember,
                LocalDate.now().minusDays(20),
                LocalDate.now().minusDays(6)  // dueDate dépassée
        );
        borrowDao.save(overdueBorrow);

        borrowService.returnBook(overdueBorrow.getId());

        Borrow updated = borrowDao.findById(overdueBorrow.getId()).orElseThrow();
        assertEquals(3.0, updated.getPenalty(), 0.01); // 6 jours × 0.50 €
        assertNotNull(updated.getReturnDate());
    }

    @Test
    @DisplayName("returnBook() → IllegalStateException si déjà retourné")
    void returnBook_alreadyReturned_throwsException() {
        borrowService.borrowBook(availableBook.getId(), activeMember.getId());
        Borrow borrow = borrowDao.findAll().get(0);

        borrowService.returnBook(borrow.getId()); // premier retour OK
        assertThrows(IllegalStateException.class,
                () -> borrowService.returnBook(borrow.getId())); // second retour → erreur
    }

    // ─── findOverdue / findActive ─────────────────────────────────────────────

    @Test
    @DisplayName("findOverdue() → retourne uniquement les emprunts en retard non retournés")
    void findOverdue_returnsOnlyOverdueBorrows() {
        // Emprunt en cours (pas en retard)
        borrowService.borrowBook(availableBook.getId(), activeMember.getId());

        // Emprunt en retard (créé manuellement)
        Borrow overdue = new Borrow(availableBook, activeMember,
                LocalDate.now().minusDays(25), LocalDate.now().minusDays(11));
        borrowDao.save(overdue);

        List<Borrow> overdueList = borrowService.findOverdue();
        assertEquals(1, overdueList.size());
    }

    @Test
    @DisplayName("countActive() et countOverdue() renvoient les bons totaux")
    void counters_returnCorrectValues() {
        borrowService.borrowBook(availableBook.getId(), activeMember.getId());
        Borrow overdue = new Borrow(availableBook, activeMember,
                LocalDate.now().minusDays(25), LocalDate.now().minusDays(11));
        borrowDao.save(overdue);

        assertEquals(2, borrowService.countActive());
        assertEquals(1, borrowService.countOverdue());
    }

    // ─── Strategy ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("setPenaltyStrategy() → NoPenalty : retard sans pénalité")
    void setPenaltyStrategy_noPenalty_zeroPenalty() {
        borrowService.setPenaltyStrategy(new NoPenaltyStrategy());

        Borrow overdue = new Borrow(availableBook, activeMember,
                LocalDate.now().minusDays(25), LocalDate.now().minusDays(11));
        borrowDao.save(overdue);

        borrowService.returnBook(overdue.getId());

        Borrow updated = borrowDao.findById(overdue.getId()).orElseThrow();
        assertEquals(0.0, updated.getPenalty());
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    private void clearTables() {
        try (var stmt = db.getConnection().createStatement()) {
            stmt.executeUpdate("DELETE FROM borrows");
            stmt.executeUpdate("DELETE FROM members");
            stmt.executeUpdate("DELETE FROM books");
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
