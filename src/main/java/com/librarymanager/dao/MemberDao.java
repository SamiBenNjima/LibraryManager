package com.librarymanager.dao;

import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.model.Member;
import com.librarymanager.model.MemberStatus;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MemberDao implements IDao<Member> {

    private final Connection connection;

    public MemberDao(DatabaseConnection db) {
        this.connection = db.getConnection();
    }

    @Override
    public void save(Member member) {
        String sql = "INSERT INTO members (first_name, last_name, email, status, registered_at) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getFirstName());
            ps.setString(2, member.getLastName());
            ps.setString(3, member.getEmail());
            ps.setString(4, member.getStatus().name());
            ps.setString(5, member.getRegisteredAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) member.setId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new RuntimeException("MemberDao.save failed: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Member> findById(int id) {
        String sql = "SELECT * FROM members WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("MemberDao.findById failed: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Member> findAll() {
        List<Member> members = new ArrayList<>();
        String sql = "SELECT * FROM members ORDER BY last_name, first_name";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) members.add(map(rs));
        } catch (SQLException e) {
            throw new RuntimeException("MemberDao.findAll failed: " + e.getMessage(), e);
        }
        return members;
    }

    @Override
    public void update(Member member) {
        String sql = "UPDATE members SET first_name=?, last_name=?, email=?, status=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, member.getFirstName());
            ps.setString(2, member.getLastName());
            ps.setString(3, member.getEmail());
            ps.setString(4, member.getStatus().name());
            ps.setInt(5, member.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("MemberDao.update failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM members WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("MemberDao.delete failed: " + e.getMessage(), e);
        }
    }

    private Member map(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setFirstName(rs.getString("first_name"));
        m.setLastName(rs.getString("last_name"));
        m.setEmail(rs.getString("email"));
        m.setStatus(MemberStatus.valueOf(rs.getString("status")));
        String date = rs.getString("registered_at");
        if (date != null) m.setRegisteredAt(LocalDate.parse(date));
        return m;
    }
}
