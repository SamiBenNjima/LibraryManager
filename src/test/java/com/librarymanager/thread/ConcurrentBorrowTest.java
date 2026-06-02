package com.librarymanager.thread;

import com.librarymanager.dao.BookDao;
import com.librarymanager.dao.BorrowDao;
import com.librarymanager.dao.MemberDao;
import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.db.DatabaseInitializer;
import com.librarymanager.model.Book;
import com.librarymanager.model.Member;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.service.BorrowService;
import com.librarymanager.service.MemberService;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Concurrence — accès simultanés à BorrowService")
class ConcurrentBorrowTest {

    private static DatabaseConnection db;
    private BookDao       bookDao;
    private MemberDao     memberDao;
    private BorrowDao     borrowDao;
    private BorrowService borrowService;
    private MemberService memberService;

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
        borrowService = new BorrowService(borrowDao, bookDao, memberService, new LibraryEventPublisher());
    }

    // ─── Tests de concurrence ────────────────────────────────────────────────

    @Test
    @DisplayName("10 threads tentent d'emprunter le dernier exemplaire → exactement 1 succès")
    void concurrentBorrow_onlyOneSucceeds() throws InterruptedException {
        // 1 seul exemplaire disponible
        Book book = new Book("Livre Unique", "Auteur", "ISBN-001", "Test", 1);
        bookDao.save(book);

        // 10 membres actifs
        List<Member> members = createMembers(10);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        CyclicBarrier barrier = new CyclicBarrier(10); // tous partent en même temps

        ExecutorService pool = Executors.newFixedThreadPool(10);
        List<Future<?>> futures = new ArrayList<>();

        for (Member member : members) {
            futures.add(pool.submit(() -> {
                try {
                    barrier.await(); // synchronisation : tous partent simultanément
                    boolean ok = borrowService.borrowBook(book.getId(), member.getId());
                    if (ok) successCount.incrementAndGet();
                    else    failureCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                }
            }));
        }

        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        // Invariant principal : exactement 1 emprunt accordé
        assertEquals(1, successCount.get(),
                "Exactement 1 thread doit réussir l'emprunt du dernier exemplaire");

        // Vérification en base : 1 seul emprunt enregistré
        assertEquals(1, borrowDao.findAll().size());

        // Vérification du stock : 0 exemplaire disponible
        Book updatedBook = bookDao.findById(book.getId()).orElseThrow();
        assertEquals(0, updatedBook.getAvailableCopies());
    }

    @Test
    @DisplayName("3 exemplaires + 10 threads → exactement 3 succès")
    void concurrentBorrow_threeCopies_threeSucceed() throws InterruptedException {
        Book book = new Book("Triple Exemplaire", "Auteur", "ISBN-003", "Test", 3);
        bookDao.save(book);
        List<Member> members = createMembers(10);

        AtomicInteger successCount = new AtomicInteger(0);
        CyclicBarrier barrier = new CyclicBarrier(10);
        ExecutorService pool = Executors.newFixedThreadPool(10);

        for (Member member : members) {
            pool.submit(() -> {
                try {
                    barrier.await();
                    boolean ok = borrowService.borrowBook(book.getId(), member.getId());
                    if (ok) successCount.incrementAndGet();
                } catch (Exception ignored) {}
            });
        }

        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(3, successCount.get());
        assertEquals(3, borrowDao.findAll().size());

        Book updatedBook = bookDao.findById(book.getId()).orElseThrow();
        assertEquals(0, updatedBook.getAvailableCopies());
    }

    @Test
    @DisplayName("Pas de corruption des données après 20 emprunts concurrents (2 exemplaires)")
    void concurrentBorrow_noDataCorruption() throws InterruptedException {
        Book book = new Book("Concurrent Book", "Auteur", "ISBN-020", "Test", 2);
        bookDao.save(book);
        List<Member> members = createMembers(20);

        ExecutorService pool = Executors.newFixedThreadPool(20);
        CyclicBarrier barrier = new CyclicBarrier(20);

        for (Member member : members) {
            pool.submit(() -> {
                try {
                    barrier.await();
                    borrowService.borrowBook(book.getId(), member.getId());
                } catch (Exception ignored) {}
            });
        }

        pool.shutdown();
        assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));

        // availableCopies ne doit jamais être négatif
        Book updatedBook = bookDao.findById(book.getId()).orElseThrow();
        assertTrue(updatedBook.getAvailableCopies() >= 0,
                "availableCopies ne doit jamais être négatif");

        // Cohérence : emprunts en base = copies empruntées
        int borrowed = book.getTotalCopies() - updatedBook.getAvailableCopies();
        assertEquals(borrowed, borrowDao.findAll().size());
    }

    // ─── Utilitaires ─────────────────────────────────────────────────────────

    private List<Member> createMembers(int count) {
        List<Member> members = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Member m = new Member("User" + i, "Test", "user" + i + "@test.com");
            memberDao.save(m);
            members.add(m);
        }
        return members;
    }

    private void clearTables() {
        try (var stmt = db.getConnection().createStatement()) {
            stmt.executeUpdate("DELETE FROM borrows");
            stmt.executeUpdate("DELETE FROM members");
            stmt.executeUpdate("DELETE FROM books");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
