package com.librarymanager.exception;

public class MemberSuspendedException extends RuntimeException {
    public MemberSuspendedException(String memberName) {
        super("Member is suspended: " + memberName);
    }
}
