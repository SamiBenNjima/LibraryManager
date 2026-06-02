package com.librarymanager.dao;

import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;
import com.librarymanager.model.MemberStatus;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BorrowDao implements IDao<Borrow> {

    private final Connection connection;

    public BorrowDao(DatabaseConnection db) {
        this.connection = db.getConnection();
    }

    @Override
    public void save(Borrow borrow) {
        String sql = "INSERT INTO borrows (book_id, member_id, borrow_date, due_date, return_date, penalty) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, borrow.getBook().getId());
            ps.setInt(2, borrow.getMember().getId());
            ps.setString(3, borrow.getBorrowDate().toString());
            ps.setString(4, borrow.getDueDate().toString());
            ps.setString(5, borrow.getReturnDate() != null ? borrow.getReturnDate().toString() : null);
            ps.setDouble(6, borrow.getPenalty());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) borrow.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.save failed: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Borrow> findById(int id) {
        String sql = buildJoinQuery() + " WHERE br.id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.findById failed: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Borrow> findAll() {
        List<Borrow> borrows = new ArrayList<>();
        String sql = buildJoinQuery() + " ORDER BY br.borrow_date DESC";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) borrows.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.findAll failed: " + e.getMessage(), e);
        }
        return borrows;
    }

    public List<Borrow> findActive() {
        List<Borrow> borrows = new ArrayList<>();
        String sql = buildJoinQuery() + " WHERE br.return_date IS NULL ORDER BY br.due_date";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) borrows.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.findActive failed: " + e.getMessage(), e);
        }
        return borrows;
    }

    public List<Borrow> findOverdue() {
        List<Borrow> borrows = new ArrayList<>();
        String today = LocalDate.now().toString();
        String sql = buildJoinQuery() + " WHERE br.return_date IS NULL AND br.due_date < ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, today);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) borrows.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.findOverdue failed: " + e.getMessage(), e);
        }
        return borrows;
    }

    public List<Borrow> findByMember(int memberId) {
        List<Borrow> borrows = new ArrayList<>();
        String sql = buildJoinQuery() + " WHERE br.member_id = ? ORDER BY br.borrow_date DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) borrows.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.findByMember failed: " + e.getMessage(), e);
        }
        return borrows;
    }

    @Override
    public void update(Borrow borrow) {
        String sql = "UPDATE borrows SET return_date=?, penalty=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, borrow.getReturnDate() != null ? borrow.getReturnDate().toString() : null);
            ps.setDouble(2, borrow.getPenalty());
            ps.setInt(3, borrow.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.update failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM borrows WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("BorrowDao.delete failed: " + e.getMessage(), e);
        }
    }

    private String buildJoinQuery() {
        return """
            SELECT br.id, br.borrow_date, br.due_date, br.return_date, br.penalty,
                   b.id AS book_id, b.title, b.author, b.isbn, b.genre,
                   b.total_copies, b.available_copies,
                   m.id AS member_id, m.first_name, m.last_name, m.email,
                   m.status, m.registered_at
            FROM borrows br
            JOIN books b   ON br.book_id   = b.id
            JOIN members m ON br.member_id = m.id
            """;
    }

    private Borrow map(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("book_id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setIsbn(rs.getString("isbn"));
        book.setGenre(rs.getString("genre"));
        book.setTotalCopies(rs.getInt("total_copies"));
        book.setAvailableCopies(rs.getInt("available_copies"));

        Member member = new Member();
        member.setId(rs.getInt("member_id"));
        member.setFirstName(rs.getString("first_name"));
        member.setLastName(rs.getString("last_name"));
        member.setEmail(rs.getString("email"));
        member.setStatus(MemberStatus.valueOf(rs.getString("status")));
        String regDate = rs.getString("registered_at");
        if (regDate != null) member.setRegisteredAt(LocalDate.parse(regDate));

        Borrow borrow = new Borrow();
        borrow.setId(rs.getInt("id"));
        borrow.setBook(book);
        borrow.setMember(member);
        borrow.setBorrowDate(LocalDate.parse(rs.getString("borrow_date")));
        borrow.setDueDate(LocalDate.parse(rs.getString("due_date")));
        String returnDate = rs.getString("return_date");
        if (returnDate != null) borrow.setReturnDate(LocalDate.parse(returnDate));
        borrow.setPenalty(rs.getDouble("penalty"));

        return borrow;
    }
}
