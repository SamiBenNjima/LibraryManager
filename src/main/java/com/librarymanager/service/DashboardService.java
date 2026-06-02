package com.librarymanager.service;

/**
 * Agrège les indicateurs du tableau de bord depuis les autres services.
 */
public class DashboardService {

    private final BookService bookService;
    private final MemberService memberService;
    private final BorrowService borrowService;

    public DashboardService(BookService bookService,
                            MemberService memberService,
                            BorrowService borrowService) {
        this.bookService = bookService;
        this.memberService = memberService;
        this.borrowService = borrowService;
    }

    public int getTotalBooks()      { return bookService.countBooks(); }
    public int getActiveMembers()   { return memberService.countActiveMembers(); }
    public int getActiveBorrows()   { return borrowService.countActive(); }
    public int getOverdueBorrows()  { return borrowService.countOverdue(); }
}
