package com.reclaim.dao;

import com.reclaim.exception.DataAccessException;
import com.reclaim.model.Claim;
import com.reclaim.model.ClaimStatus;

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
 * Data Access Object for the {@code claims} table.
 *
 * The claimant's private identifying details are selected ONLY by the
 * methods whose names end in "ForAdmin". All other queries leave them out,
 * so they cannot reach a claimant's or finder's page.
 */
public class ClaimDAO {

    private static final Logger LOG = Logger.getLogger(ClaimDAO.class.getName());

    private static final String PUBLIC_COLUMNS =
            "c.id, c.item_id, c.claimant_id, c.lost_item_id, c.explanation, c.status, c.decided_by, c.decided_at, "
                    + "c.decision_note, c.evidence_checked, c.created_at, u.full_name AS claimant_name, "
                    + "u.email AS claimant_email, i.title AS item_title, d.full_name AS decider_name";
    private static final String FROM =
            " FROM claims c JOIN users u ON u.id = c.claimant_id JOIN items i ON i.id = c.item_id "
                    + "LEFT JOIN users d ON d.id = c.decided_by ";

    /**
     * Inserts a claim only while the found report is still open. The check and
     * the insert are one statement; its locking read waits for an
     * administrator's decision on the same item that is being saved.
     * @return the new id, or 0 if the report is no longer open
     */
    public int create(Claim claim) {
        String sql = "INSERT INTO claims (item_id, claimant_id, lost_item_id, explanation, private_details) "
                + "SELECT id, ?, ?, ?, ? FROM items WHERE id = ? AND type = 'FOUND' AND status = 'OPEN' "
                + "LOCK IN SHARE MODE";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, claim.getClaimantId());
            if (claim.getLostItemId() == null) ps.setNull(2, Types.INTEGER);
            else ps.setInt(2, claim.getLostItemId());
            ps.setString(3, claim.getExplanation());
            ps.setString(4, claim.getPrivateDetails());
            ps.setInt(5, claim.getItemId());
            if (ps.executeUpdate() == 0) return 0;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("No id generated for new claim");
                claim.setId(keys.getInt(1));
                return claim.getId();
            }
        } catch (SQLException e) {
            throw fail("create claim", e);
        }
    }

    /** A claimant's own claims, newest first (no private details). */
    public List<Claim> findByClaimant(int claimantId) {
        return list(FROM + "WHERE c.claimant_id = ? ORDER BY c.created_at DESC, c.id DESC", claimantId);
    }

    /** Claims on one FOUND item, for the finder's view (no private details). */
    public List<Claim> findByItem(int itemId) {
        return list(FROM + "WHERE c.item_id = ? ORDER BY c.created_at ASC, c.id ASC", itemId);
    }

    /** True if this user already has a pending claim on the item. */
    public boolean hasPendingClaim(int itemId, int claimantId) {
        String sql = "SELECT 1 FROM claims WHERE item_id = ? AND claimant_id = ? AND status = 'PENDING'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.setInt(2, claimantId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw fail("check pending claim", e);
        }
    }

    /** The claimant withdraws their own pending claim. @return true if a row was updated */
    public boolean withdraw(int claimId, int claimantId) {
        String sql = "UPDATE claims SET status = 'WITHDRAWN' WHERE id = ? AND claimant_id = ? AND status = 'PENDING'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            ps.setInt(2, claimantId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw fail("withdraw claim", e);
        }
    }

    // ------------------------------------------------------------------
    //  Admin module
    // ------------------------------------------------------------------

    /** All claims, optionally of one status, pending first (no private details in the list). */
    public List<Claim> findAllForAdmin(ClaimStatus status) {
        String where = status == null ? "" : "WHERE c.status = ? ";
        String sql = FROM + where + "ORDER BY (c.status = 'PENDING') DESC, c.created_at DESC LIMIT 200";
        return list(sql, status == null ? null : status.name());
    }

    /** One claim including the claimant's private identifying details. Admin module only. */
    public Claim findByIdForAdmin(int claimId) {
        try (Connection con = DBConnection.getConnection()) {
            return findByIdForAdmin(con, claimId);
        } catch (SQLException e) {
            throw fail("find claim", e);
        }
    }

    /** The same, on the caller's connection, after locking the claim row until the transaction ends. */
    public Claim lockAndFindForAdmin(Connection con, int claimId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM claims WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, claimId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
            }
        }
        return findByIdForAdmin(con, claimId);
    }

    private Claim findByIdForAdmin(Connection con, int claimId) throws SQLException {
        String sql = "SELECT " + PUBLIC_COLUMNS + ", c.private_details" + FROM + "WHERE c.id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Claim claim = map(rs);
                claim.setPrivateDetails(rs.getString("private_details"));
                return claim;
            }
        }
    }

    /** Records an administrator's decision, on the caller's connection (part of a transaction). */
    public boolean decide(Connection con, int claimId, ClaimStatus status, int adminId, String note, String evidence)
            throws SQLException {
        String sql = "UPDATE claims SET status = ?, decided_by = ?, decided_at = CURRENT_TIMESTAMP, "
                + "decision_note = ?, evidence_checked = ? WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, adminId);
            ps.setString(3, note);
            if (evidence == null) ps.setNull(4, Types.VARCHAR);
            else ps.setString(4, evidence);
            ps.setInt(5, claimId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Ids of the other pending claims on an item (they are rejected when one is approved). */
    public List<Integer> otherPendingIds(Connection con, int itemId, int exceptClaimId) throws SQLException {
        String sql = "SELECT id FROM claims WHERE item_id = ? AND status = 'PENDING' AND id <> ? FOR UPDATE";
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.setInt(2, exceptClaimId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    /** True if another claim on the item is already approved (checked inside the transaction). */
    public boolean hasOtherApproved(Connection con, int itemId, int exceptClaimId) throws SQLException {
        String sql = "SELECT 1 FROM claims WHERE item_id = ? AND status = 'APPROVED' AND id <> ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            ps.setInt(2, exceptClaimId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Claims by status, for the admin dashboard. */
    public Map<String, Integer> countByStatus() {
        Map<String, Integer> counts = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT status, COUNT(*) FROM claims GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) counts.put(rs.getString(1), rs.getInt(2));
            return counts;
        } catch (SQLException e) {
            throw fail("count claims", e);
        }
    }

    /** Pending claim counts per FOUND item, for badges. */
    public Map<Integer, Integer> pendingCountsByItem() {
        Map<Integer, Integer> counts = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT item_id, COUNT(*) FROM claims WHERE status = 'PENDING' GROUP BY item_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) counts.put(rs.getInt(1), rs.getInt(2));
            return counts;
        } catch (SQLException e) {
            throw fail("count pending claims", e);
        }
    }

    private List<Claim> list(String fromWhere, Object param) {
        String sql = "SELECT " + PUBLIC_COLUMNS + fromWhere;
        List<Claim> claims = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (param != null) ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) claims.add(map(rs));
            }
            return claims;
        } catch (SQLException e) {
            throw fail("list claims", e);
        }
    }

    private Claim map(ResultSet rs) throws SQLException {
        Claim c = new Claim();
        c.setId(rs.getInt("id"));
        c.setItemId(rs.getInt("item_id"));
        c.setClaimantId(rs.getInt("claimant_id"));
        int lost = rs.getInt("lost_item_id");
        c.setLostItemId(rs.wasNull() ? null : lost);
        c.setExplanation(rs.getString("explanation"));
        c.setStatus(ClaimStatus.fromString(rs.getString("status")));
        int decider = rs.getInt("decided_by");
        c.setDecidedBy(rs.wasNull() ? null : decider);
        c.setDecidedByName(rs.getString("decider_name"));
        Timestamp decided = rs.getTimestamp("decided_at");
        c.setDecidedAt(decided == null ? null : decided.toLocalDateTime());
        c.setDecisionNote(rs.getString("decision_note"));
        c.setEvidenceChecked(rs.getString("evidence_checked"));
        Timestamp created = rs.getTimestamp("created_at");
        c.setCreatedAt(created == null ? null : created.toLocalDateTime());
        c.setClaimantName(rs.getString("claimant_name"));
        c.setClaimantEmail(rs.getString("claimant_email"));
        c.setItemTitle(rs.getString("item_title"));
        return c;
    }

    private static DataAccessException fail(String action, SQLException e) {
        LOG.log(Level.SEVERE, "Database error while trying to " + action, e);
        return new DataAccessException("Database error while trying to " + action, e);
    }
}
