package com.reclaim.dao;

import com.reclaim.exception.DataAccessException;
import com.reclaim.model.Notification;
import com.reclaim.model.NotificationType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for the {@code notifications} table.
 *
 * Security rule: every read and every update filters on {@code user_id}, so a
 * user can never see or change another user's notifications, even by
 * guessing ids.
 */
public class NotificationDAO {

    private static final Logger LOG = Logger.getLogger(NotificationDAO.class.getName());

    private static final String COLUMNS =
            "id, user_id, type, title, message, link, ref_entity, ref_id, dedup_key, is_read, created_at, read_at";

    /**
     * Inserts a notification on the caller's connection (so it commits or rolls
     * back together with the change it describes). A row with the same
     * (user_id, dedup_key) is silently skipped.
     * @return true if a new row was inserted
     */
    public boolean create(Connection con, Notification n) throws SQLException {
        String sql = "INSERT IGNORE INTO notifications (user_id, type, title, message, link, ref_entity, ref_id, dedup_key) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, n.getUserId());
            ps.setString(2, n.getType().name());
            ps.setString(3, cut(n.getTitle(), 120));
            ps.setString(4, cut(n.getMessage(), 500));
            setNullable(ps, 5, cut(n.getLink(), 255));
            setNullable(ps, 6, n.getRefEntity());
            if (n.getRefId() == null) ps.setNull(7, Types.INTEGER);
            else ps.setInt(7, n.getRefId());
            setNullable(ps, 8, cut(n.getDedupKey(), 100));
            return ps.executeUpdate() > 0;
        }
    }

    /** Inserts a notification on its own connection. */
    public boolean create(Notification n) {
        try (Connection con = DBConnection.getConnection()) {
            return create(con, n);
        } catch (SQLException e) {
            throw fail("create a notification", e);
        }
    }

    public int countUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw fail("count notifications", e);
        }
    }

    /** The user's notifications, newest first. */
    public List<Notification> findByUser(int userId, boolean unreadOnly, int limit) {
        String sql = "SELECT " + COLUMNS + " FROM notifications WHERE user_id = ?"
                + (unreadOnly ? " AND is_read = 0" : "") + " ORDER BY id DESC LIMIT ?";
        List<Notification> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw fail("list notifications", e);
        }
    }

    /** One notification, only if it belongs to this user; otherwise null. */
    public Notification findForUser(int id, int userId) {
        String sql = "SELECT " + COLUMNS + " FROM notifications WHERE id = ? AND user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw fail("read a notification", e);
        }
    }

    /** Marks one of the user's own notifications as read. False if it is not theirs (or was already read). */
    public boolean markRead(int id, int userId) {
        String sql = "UPDATE notifications SET is_read = 1, read_at = CURRENT_TIMESTAMP WHERE id = ? AND user_id = ? AND is_read = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw fail("mark a notification as read", e);
        }
    }

    /** @return how many notifications were marked as read */
    public int markAllRead(int userId) {
        String sql = "UPDATE notifications SET is_read = 1, read_at = CURRENT_TIMESTAMP WHERE user_id = ? AND is_read = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("mark notifications as read", e);
        }
    }

    private static Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getInt("id"));
        n.setUserId(rs.getInt("user_id"));
        n.setType(NotificationType.fromString(rs.getString("type")));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setLink(rs.getString("link"));
        n.setRefEntity(rs.getString("ref_entity"));
        int refId = rs.getInt("ref_id");
        n.setRefId(rs.wasNull() ? null : refId);
        n.setDedupKey(rs.getString("dedup_key"));
        n.setRead(rs.getBoolean("is_read"));
        Timestamp created = rs.getTimestamp("created_at");
        n.setCreatedAt(created == null ? null : created.toLocalDateTime());
        Timestamp read = rs.getTimestamp("read_at");
        n.setReadAt(read == null ? null : read.toLocalDateTime());
        return n;
    }

    private static void setNullable(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value);
    }

    private static String cut(String value, int max) {
        if (value == null) return null;
        return value.length() > max ? value.substring(0, max - 1) + "…" : value;
    }

    private static DataAccessException fail(String action, SQLException e) {
        LOG.log(Level.SEVERE, "Database error while trying to " + action, e);
        return new DataAccessException("Database error while trying to " + action, e);
    }
}
