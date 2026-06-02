package com.librarymanager.exception;

public class NoAvailableCopyException extends RuntimeException {
    public NoAvailableCopyException(String bookTitle) {
        super("No available copy for: " + bookTitle);
    }
}
