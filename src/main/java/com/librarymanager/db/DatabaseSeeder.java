package com.librarymanager.db;

import com.librarymanager.dao.BookDao;
import com.librarymanager.dao.BorrowDao;
import com.librarymanager.dao.MemberDao;
import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;

/**
 * Insère des données de démonstration au premier lancement si la base est vide.
 */
public class DatabaseSeeder {

    private static final Logger log = Logger.getLogger(DatabaseSeeder.class.getName());

    private final BookDao   bookDao;
    private final MemberDao memberDao;
    private final BorrowDao borrowDao;
    private final Connection connection;

    public DatabaseSeeder(DatabaseConnection db, BookDao bookDao,
                          MemberDao memberDao, BorrowDao borrowDao) {
        this.connection = db.getConnection();
        this.bookDao    = bookDao;
        this.memberDao  = memberDao;
        this.borrowDao  = borrowDao;
    }

    /** Lance le seeding uniquement si les tables sont vides. */
    public void seed() {
        if (isDatabasePopulated()) {
            log.info("[Seeder] Database already populated — skipping seed.");
            return;
        }
        log.info("[Seeder] Seeding demo data...");
        List<Book>   books   = seedBooks();
        List<Member> members = seedMembers();
        seedBorrows(books, members);
        log.info("[Seeder] Done. " + books.size() + " books, " + members.size() + " members inserted.");
    }

    // ─── Livres ──────────────────────────────────────────────────────────────

    private List<Book> seedBooks() {
        List<Book> books = List.of(
            new Book("Clean Code",                    "Robert C. Martin",   "978-0132350884", "Informatique",  3),
            new Book("The Pragmatic Programmer",      "David Thomas",        "978-0201616224", "Informatique",  2),
            new Book("Design Patterns (GoF)",         "Gang of Four",        "978-0201633610", "Informatique",  2),
            new Book("Java Concurrency in Practice",  "Brian Goetz",         "978-0321349606", "Informatique",  1),
            new Book("Effective Java",                "Joshua Bloch",        "978-0134685991", "Informatique",  2),
            new Book("Introduction aux algorithmes",  "Cormen & al.",        "978-0262033848", "Algorithmique", 3),
            new Book("Le Petit Prince",               "Antoine de St-Exupéry","978-2070612758","Littérature",   4),
            new Book("1984",                          "George Orwell",        "978-2070368228", "Littérature",  3),
            new Book("Dune",                          "Frank Herbert",        "978-2266233200", "Science-Fiction",2),
            new Book("Fondation",                     "Isaac Asimov",         "978-2070360536", "Science-Fiction",2),
            new Book("Le Seigneur des Anneaux",       "J.R.R. Tolkien",       "978-2267025323", "Fantasy",      1),
            new Book("Harry Potter T1",               "J.K. Rowling",         "978-2070541270", "Fantasy",      4),
            new Book("L'Art de la Guerre",            "Sun Tzu",              "978-2080700162", "Histoire",     2),
            new Book("Sapiens",                       "Yuval Noah Harari",    "978-2226257017", "Histoire",     3),
            new Book("Pensées pour moi-même",         "Marc Aurèle",          "978-2081307827", "Philosophie",  2)
        );
        books.forEach(bookDao::save);
        return books;
    }

    // ─── Membres ─────────────────────────────────────────────────────────────

    private List<Member> seedMembers() {
        List<Member> members = List.of(
            new Member("Alice",   "Dupont",    "alice.dupont@email.com"),
            new Member("Bob",     "Martin",    "bob.martin@email.com"),
            new Member("Clara",   "Fontaine",  "clara.fontaine@email.com"),
            new Member("David",   "Leclerc",   "david.leclerc@email.com"),
            new Member("Emma",    "Bernard",   "emma.bernard@email.com"),
            new Member("Félix",   "Morel",     "felix.morel@email.com"),
            new Member("Gaëlle",  "Petit",     "gaelle.petit@email.com"),
            new Member("Hugo",    "Roux",      "hugo.roux@email.com"),
            new Member("Inès",    "Laurent",   "ines.laurent@email.com"),
            new Member("Jules",   "Simon",     "jules.simon@email.com")
        );
        members.forEach(memberDao::save);

        // Suspendre un membre pour la démo
        Member suspended = members.get(9); // Jules Simon
        suspended.setStatus(com.librarymanager.model.MemberStatus.SUSPENDED);
        memberDao.update(suspended);

        return members;
    }

    // ─── Emprunts ─────────────────────────────────────────────────────────────

    private void seedBorrows(List<Book> books, List<Member> members) {
        LocalDate today = LocalDate.now();

        // Emprunt en cours — retour dans les délais
        createBorrow(books.get(0), members.get(0), today.minusDays(5),  today.plusDays(9));
        createBorrow(books.get(1), members.get(1), today.minusDays(3),  today.plusDays(11));
        createBorrow(books.get(4), members.get(2), today.minusDays(7),  today.plusDays(7));
        createBorrow(books.get(6), members.get(3), today.minusDays(1),  today.plusDays(13));
        createBorrow(books.get(8), members.get(4), today.minusDays(10), today.plusDays(4));

        // Emprunts EN RETARD (dueDate dépassée, pas encore retournés)
        createBorrow(books.get(2), members.get(5), today.minusDays(20), today.minusDays(6));
        createBorrow(books.get(3), members.get(6), today.minusDays(30), today.minusDays(16));
        createBorrow(books.get(5), members.get(7), today.minusDays(18), today.minusDays(4));

        // Emprunts déjà retournés (historique)
        createReturnedBorrow(books.get(9),  members.get(0), today.minusDays(40), today.minusDays(26), today.minusDays(28));
        createReturnedBorrow(books.get(10), members.get(1), today.minusDays(35), today.minusDays(21), today.minusDays(20));
        createReturnedBorrow(books.get(11), members.get(2), today.minusDays(60), today.minusDays(46), today.minusDays(44));
        // Retour tardif (avec pénalité)
        createReturnedBorrow(books.get(12), members.get(3), today.minusDays(50), today.minusDays(36), today.minusDays(28));
    }

    private void createBorrow(Book book, Member member, LocalDate borrowDate, LocalDate dueDate) {
        Borrow borrow = new Borrow(book, member, borrowDate, dueDate);
        borrowDao.save(borrow);
        // Décrémenter les exemplaires disponibles
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookDao.update(book);
    }

    private void createReturnedBorrow(Book book, Member member,
                                      LocalDate borrowDate, LocalDate dueDate, LocalDate returnDate) {
        Borrow borrow = new Borrow(book, member, borrowDate, dueDate);
        borrow.setReturnDate(returnDate);
        if (returnDate.isAfter(dueDate)) {
            long daysLate = java.time.temporal.ChronoUnit.DAYS.between(dueDate, returnDate);
            borrow.setPenalty(Math.round(daysLate * 0.5 * 100.0) / 100.0);
        }
        borrowDao.save(borrow);
        // Livre retourné → exemplaires inchangés (déjà disponible)
    }

    // ─── Utilitaire ──────────────────────────────────────────────────────────

    private boolean isDatabasePopulated() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM books")) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            return false;
        }
    }
}
