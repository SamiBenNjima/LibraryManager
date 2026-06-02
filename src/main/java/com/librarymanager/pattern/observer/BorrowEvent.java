package com.librarymanager.pattern.observer;

import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;

import java.time.LocalDateTime;

public class BorrowEvent {

    public enum Type { BORROW_REGISTERED, BOOK_RETURNED, OVERDUE_DETECTED }

    private final Type type;
    private final Borrow borrow;
    private final LocalDateTime timestamp;

    public BorrowEvent(Type type, Borrow borrow) {
        this.type = type;
        this.borrow = borrow;
        this.timestamp = LocalDateTime.now();
    }

    public Type getType()            { return type; }
    public Borrow getBorrow()        { return borrow; }
    public Book getBook()            { return borrow.getBook(); }
    public Member getMember()        { return borrow.getMember(); }
    public LocalDateTime getTimestamp() { return timestamp; }
}
