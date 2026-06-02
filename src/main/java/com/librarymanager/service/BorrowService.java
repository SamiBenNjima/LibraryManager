package com.librarymanager.service;

import com.librarymanager.dao.BookDao;
import com.librarymanager.dao.BorrowDao;
import com.librarymanager.exception.MemberSuspendedException;
import com.librarymanager.exception.NoAvailableCopyException;
import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;
import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.pattern.strategy.FixedPenaltyStrategy;
import com.librarymanager.pattern.strategy.PenaltyStrategy;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class BorrowService {

    /** Durée standard d'un emprunt en jours. */
    public static final int DEFAULT_LOAN_DAYS = 14;

    private final BorrowDao borrowDao;
    private final BookDao bookDao;
    private final MemberService memberService;
    private final LibraryEventPublisher publisher;

    private PenaltyStrategy penaltyStrategy;

    /**
     * Verrou fin-grain pour la section critique "vérifier disponibilité → décrémenter".
     * ReentrantLock permet un tryLock avec timeout pour éviter tout deadlock.
     */
    private final ReentrantLock borrowLock = new ReentrantLock(true); // fair=true : FIFO

    public BorrowService(BorrowDao borrowDao,
                         BookDao bookDao,
                         MemberService memberService,
                         LibraryEventPublisher publisher) {
        this.borrowDao = borrowDao;
        this.bookDao = bookDao;
        this.memberService = memberService;
        this.publisher = publisher;
        this.penaltyStrategy = new FixedPenaltyStrategy();
    }

    // ─── Emprunt ─────────────────────────────────────────────────────────────

    /**
     * Enregistre un emprunt de façon thread-safe.
     * Utilise tryLock(500ms) : si le verrou n'est pas disponible dans ce délai,
     * retourne false plutôt que de bloquer indéfiniment.
     *
     * @throws NoAvailableCopyException  si aucun exemplaire n'est disponible
     * @throws MemberSuspendedException  si le membre est suspendu
     * @return true si l'emprunt a été enregistré, false si le verrou n'a pu être acquis
     */
    public boolean borrowBook(int bookId, int memberId) {
        try {
            if (!borrowLock.tryLock(500, TimeUnit.MILLISECONDS)) {
                return false; // système occupé — l'appelant peut réessayer
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }

        try {
            Book book = bookDao.findById(bookId)
                    .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));

            Member member = memberService.findById(memberId)
                    .orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));

            if (!member.isActive()) {
                throw new MemberSuspendedException(member.getFullName());
            }

            if (!book.isAvailable()) {
                throw new NoAvailableCopyException(book.getTitle());
            }

            // Section critique : vérification + décrémentation atomiques
            book.setAvailableCopies(book.getAvailableCopies() - 1);
            bookDao.update(book);

            LocalDate today  = LocalDate.now();
            LocalDate dueDate = today.plusDays(DEFAULT_LOAN_DAYS);
            Borrow borrow = new Borrow(book, member, today, dueDate);
            borrowDao.save(borrow);

            publisher.publishBorrowRegistered(new BorrowEvent(BorrowEvent.Type.BORROW_REGISTERED, borrow));
            return true;

        } finally {
            borrowLock.unlock();
        }
    }

    // ─── Retour ──────────────────────────────────────────────────────────────

    /**
     * Valide le retour d'un livre.
     * synchronized suffit ici : opération simple sans timeout nécessaire.
     */
    public synchronized void returnBook(int borrowId) {
        Borrow borrow = borrowDao.findById(borrowId)
                .orElseThrow(() -> new IllegalArgumentException("Borrow not found: " + borrowId));

        if (borrow.isReturned()) {
            throw new IllegalStateException("Book already returned for borrow id: " + borrowId);
        }

        borrow.setReturnDate(LocalDate.now());

        if (borrow.isOverdue()) {
            double penalty = penaltyStrategy.calculate(borrow.getDaysLate());
            borrow.setPenalty(penalty);
        }

        borrowDao.update(borrow);

        Book book = borrow.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookDao.update(book);

        publisher.publishBookReturned(new BorrowEvent(BorrowEvent.Type.BOOK_RETURNED, borrow));
    }

    // ─── Consultation ────────────────────────────────────────────────────────

    public List<Borrow> findAll() {
        return borrowDao.findAll();
    }

    public List<Borrow> findActive() {
        return borrowDao.findActive();
    }

    public List<Borrow> findOverdue() {
        return borrowDao.findOverdue();
    }

    public int countActive() {
        return borrowDao.findActive().size();
    }

    public int countOverdue() {
        return borrowDao.findOverdue().size();
    }

    // ─── Configuration ───────────────────────────────────────────────────────

    /** Permet de changer la stratégie de calcul des pénalités à chaud. */
    public void setPenaltyStrategy(PenaltyStrategy penaltyStrategy) {
        this.penaltyStrategy = penaltyStrategy;
    }

    public PenaltyStrategy getPenaltyStrategy() {
        return penaltyStrategy;
    }
}
