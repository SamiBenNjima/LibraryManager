package com.librarymanager.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Borrow model")
class BorrowTest {

    private Book   book;
    private Member member;

    @BeforeEach
    void setUp() {
        book = new Book("Clean Code", "Martin", "123", "Tech", 1);
        book.setId(1);
        member = new Member("Alice", "Dupont", "alice@mail.com");
        member.setId(1);
    }

    @Test
    @DisplayName("isOverdue() → false si retour pas encore prévu")
    void notOverdue_whenDueDateInFuture() {
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(3), LocalDate.now().plusDays(11));
        assertFalse(b.isOverdue());
    }

    @Test
    @DisplayName("isOverdue() → true si dueDate dépassée et pas retourné")
    void overdue_whenDueDatePassed() {
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        assertTrue(b.isOverdue());
    }

    @Test
    @DisplayName("getDaysLate() calcule le bon écart")
    void getDaysLate_correctCount() {
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        assertEquals(6, b.getDaysLate());
    }

    @Test
    @DisplayName("isOverdue() → false si retourné à temps")
    void notOverdue_whenReturnedOnTime() {
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(10), LocalDate.now().minusDays(3));
        b.setReturnDate(LocalDate.now().minusDays(5));
        assertFalse(b.isOverdue());
    }

    @Test
    @DisplayName("isOverdue() → true si retourné en retard")
    void overdue_whenReturnedLate() {
        LocalDate due = LocalDate.now().minusDays(10);
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(25), due);
        b.setReturnDate(LocalDate.now().minusDays(5)); // 5 jours après dueDate
        assertTrue(b.isOverdue());
        assertEquals(5, b.getDaysLate());
    }

    @Test
    @DisplayName("isReturned() → true uniquement si returnDate renseignée")
    void isReturned_onlyWhenReturnDateSet() {
        Borrow b = new Borrow(book, member, LocalDate.now().minusDays(5), LocalDate.now().plusDays(9));
        assertFalse(b.isReturned());
        b.setReturnDate(LocalDate.now());
        assertTrue(b.isReturned());
    }
}
