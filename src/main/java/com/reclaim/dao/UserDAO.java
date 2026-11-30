package com.reclaim.dao;

import com.reclaim.exception.DataAccessException;
import com.reclaim.model.User;
import com.reclaim.model.UserType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for the {@code users} table.
 * All SQL for users lives here and every query uses a PreparedStatement
 * (parameters are bound, never concatenated, which prevents SQL injection).
 */
public class UserDAO {

    private static final Logger LOG = Logger.getLogger(UserDAO.class.getName());

    private static final String COLUMNS =
            "id, full_name, email, password_hash, user_type, university_id, department, phone, role, is_active, created_at, last_login_at";

    /** Inserts a new user and returns the generated id. */
    public int create(User user) {
        String sql = "INSERT INTO users (full_name, email, password_hash, user_type, university_id, department, phone) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getUserType().name());
            setNullableString(ps, 5, user.getUniversityId());
            setNullableString(ps, 6, user.getDepartment());
            setNullableString(ps, 7, user.getPhone());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    user.setId(id);
                    return id;
                }
            }
            throw new SQLException("No id generated for new user");
        } catch (SQLException e) {
            throw fail("create user", e);
        }
    }

    public User findByEmail(String email) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("find user by email", e);
        }
    }

    public User findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM users WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("find user by id", e);
        }
    }

    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw fail("check email", e);
        }
    }

    /** Updates the editable profile fields (not email or password). */
    public void updateProfile(User user) {
        String sql = "UPDATE users SET full_name = ?, user_type = ?, university_id = ?, department = ?, phone = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getUserType().name());
            setNullableString(ps, 3, user.getUniversityId());
            setNullableString(ps, 4, user.getDepartment());
            setNullableString(ps, 5, user.getPhone());
            ps.setInt(6, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update profile", e);
        }
    }

    public void updatePassword(int userId, String passwordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update password", e);
        }
    }

    public void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("update last login", e);
        }
    }

    /** Current role and active flag of an account, read on every request by AuthFilter. Null if deleted. */
    public User findAccessById(int id) {
        String sql = "SELECT role, is_active FROM users WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                User u = new User();
                u.setId(id);
                u.setRole(rs.getString("role"));
                u.setActive(rs.getBoolean("is_active"));
                return u;
            }
        } catch (SQLException e) {
            throw fail("check account access", e);
        }
    }

    /** Every account for the admin user list, newest first. Password hashes are not loaded. */
    public List<User> findAll() {
        String sql = "SELECT " + COLUMNS.replace("password_hash, ", "") + " FROM users ORDER BY created_at DESC, id DESC";
        List<User> users = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(map(rs, false));
            }
            return users;
        } catch (SQLException e) {
            throw fail("list users", e);
        }
    }

    /** Activates or deactivates an ordinary account, on the caller's connection. Administrators are never changed here. */
    public boolean setActive(Connection con, int userId, boolean active) throws SQLException {
        String sql = "UPDATE users SET is_active = ? WHERE id = ? AND role = 'USER'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Accounts by role and state, for the admin dashboard. */
    public Map<String, Integer> countAccounts() {
        String sql = "SELECT CASE WHEN is_active = 0 THEN 'INACTIVE' ELSE role END, COUNT(*) FROM users GROUP BY 1";
        Map<String, Integer> counts = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) counts.put(rs.getString(1), rs.getInt(2));
            return counts;
        } catch (SQLException e) {
            throw fail("count users", e);
        }
    }

    /** Ids of every active administrator: the recipients of claim notifications. */
    public List<Integer> findActiveAdminIds() {
        String sql = "SELECT id FROM users WHERE role = 'ADMIN' AND is_active = 1";
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) ids.add(rs.getInt(1));
            return ids;
        } catch (SQLException e) {
            throw fail("list administrators", e);
        }
    }

    /** Converts the current ResultSet row into a User bean. */
    private User map(ResultSet rs) throws SQLException {
        return map(rs, true);
    }

    private User map(ResultSet rs, boolean withHash) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        if (withHash) u.setPasswordHash(rs.getString("password_hash"));
        u.setUserType(UserType.fromString(rs.getString("user_type")));
        u.setUniversityId(rs.getString("university_id"));
        u.setDepartment(rs.getString("department"));
        u.setPhone(rs.getString("phone"));
        u.setRole(rs.getString("role"));
        u.setActive(rs.getBoolean("is_active"));
        Timestamp created = rs.getTimestamp("created_at");
        u.setCreatedAt(created == null ? null : created.toLocalDateTime());
        Timestamp lastLogin = rs.getTimestamp("last_login_at");
        u.setLastLoginAt(lastLogin == null ? null : lastLogin.toLocalDateTime());
        return u;
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value);
    }

    private static DataAccessException fail(String action, SQLException e) {
        LOG.log(Level.SEVERE, "Database error while trying to " + action, e);
        return new DataAccessException("Database error while trying to " + action, e);
    }
}
