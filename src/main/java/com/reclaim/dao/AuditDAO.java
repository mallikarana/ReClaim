package com.reclaim.dao;

import com.reclaim.exception.DataAccessException;
import com.reclaim.util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for {@code audit_log}: one row per administrative action.
 * {@link #log} runs on the caller's connection so the audit row is saved in
 * the same transaction as the change it describes.
 */
public class AuditDAO {

    private static final Logger LOG = Logger.getLogger(AuditDAO.class.getName());

    public void log(Connection con, int actorId, String action, String entity, int entityId, String details)
            throws SQLException {
        String sql = "INSERT INTO audit_log (actor_id, action, entity, entity_id, details) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, actorId);
            ps.setString(2, action);
            ps.setString(3, entity);
            ps.setInt(4, entityId);
            if (details == null) ps.setNull(5, Types.VARCHAR);
            else ps.setString(5, details.length() > 500 ? details.substring(0, 500) : details);
            ps.executeUpdate();
        }
    }

    /** Most recent entries, newest first, as simple rows for the audit page. */
    public List<Map<String, String>> recent(int limit) {
        String sql = "SELECT a.created_at, a.action, a.entity, a.entity_id, a.details, u.full_name "
                + "FROM audit_log a LEFT JOIN users u ON u.id = a.actor_id ORDER BY a.id DESC LIMIT ?";
        List<Map<String, String>> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, String> row = new LinkedHashMap<>();
                    Timestamp at = rs.getTimestamp("created_at");
                    row.put("at", at == null ? "" : DateUtil.formatDateTime(at.toLocalDateTime()));
                    row.put("actor", rs.getString("full_name"));
                    row.put("action", rs.getString("action"));
                    row.put("entity", rs.getString("entity"));
                    row.put("entityId", rs.getString("entity_id"));
                    row.put("details", rs.getString("details"));
                    rows.add(row);
                }
            }
            return rows;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Database error while reading the audit log", e);
            throw new DataAccessException("Database error while reading the audit log", e);
        }
    }
}
