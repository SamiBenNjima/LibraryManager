package com.librarymanager.service;

import com.librarymanager.dao.BorrowDao;
import com.librarymanager.dao.MemberDao;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;
import com.librarymanager.model.MemberStatus;

import java.util.List;
import java.util.Optional;

public class MemberService {

    private final MemberDao memberDao;
    private final BorrowDao borrowDao;

    public MemberService(MemberDao memberDao, BorrowDao borrowDao) {
        this.memberDao = memberDao;
        this.borrowDao = borrowDao;
    }

    public void register(Member member) {
        memberDao.save(member);
    }

    public void update(Member member) {
        memberDao.update(member);
    }

    public void suspend(int memberId) {
        Member member = findByIdOrThrow(memberId);
        member.setStatus(MemberStatus.SUSPENDED);
        memberDao.update(member);
    }

    public void activate(int memberId) {
        Member member = findByIdOrThrow(memberId);
        member.setStatus(MemberStatus.ACTIVE);
        memberDao.update(member);
    }

    public void delete(int memberId) {
        memberDao.delete(memberId);
    }

    public Optional<Member> findById(int id) {
        return memberDao.findById(id);
    }

    public List<Member> findAll() {
        return memberDao.findAll();
    }

    public List<Borrow> getBorrowHistory(int memberId) {
        return borrowDao.findByMember(memberId);
    }

    public int countActiveMembers() {
        return (int) memberDao.findAll().stream()
                .filter(Member::isActive)
                .count();
    }

    private Member findByIdOrThrow(int memberId) {
        return memberDao.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found: " + memberId));
    }
}
