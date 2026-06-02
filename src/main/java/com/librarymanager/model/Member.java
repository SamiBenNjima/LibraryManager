package com.librarymanager.model;

import java.time.LocalDate;

public class Member {

    private int id;
    private String firstName;
    private String lastName;
    private String email;
    private MemberStatus status;
    private LocalDate registeredAt;

    public Member() {}

    public Member(String firstName, String lastName, String email) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.status = MemberStatus.ACTIVE;
        this.registeredAt = LocalDate.now();
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public MemberStatus getStatus() { return status; }
    public void setStatus(MemberStatus status) { this.status = status; }

    public LocalDate getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDate registeredAt) { this.registeredAt = registeredAt; }

    @Override
    public String toString() {
        return String.format("Member{id=%d, name='%s %s', email='%s', status=%s}",
                id, firstName, lastName, email, status);
    }
}
