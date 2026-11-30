package com.reclaim.dao;

import com.reclaim.exception.DataAccessException;
import com.reclaim.model.CampusLocation;
import com.reclaim.model.Category;
import com.reclaim.model.Colour;
import com.reclaim.model.CustodyStatus;
import com.reclaim.model.FinderHandover;
import com.reclaim.model.Item;
import com.reclaim.model.ItemFilter;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for the {@code items} table (lost / found reports).
 * Queries join {@code users} to show the reporter's name.
 *
 * Private ownership details live in {@code item_private_details} and are
 * never part of {@link #SELECT}; only {@link #findPrivateDetails(int)} reads
 * them, and only the admin module calls it.
 */
public class ItemDAO {

    private static final Logger LOG = Logger.getLogger(ItemDAO.class.getName());

    private static final String SELECT =
            "SELECT i.id, i.user_id, i.type, i.title, i.category, i.description, i.colour, i.location, "
                    + "i.location_specified, i.location_details, i.incident_date, i.incident_start_time, "
                    + "i.incident_end_time, i.image_path, i.status, i.is_complete, i.finder_handover, "
                    + "i.handover_recipient, i.handover_date, i.handover_time, i.handover_declared_at, "
                    + "i.custody_status, i.custody_verified_by, i.custody_verified_at, i.custody_note, "
                    + "i.created_at, i.updated_at, u.full_name AS reporter_name, v.full_name AS verifier_name "
                    + "FROM items i JOIN users u ON u.id = i.user_id "
                    + "LEFT JOIN users v ON v.id = i.custody_verified_by ";

    /** Upper bound on rows returned by the Browse page. */
    public static final int BROWSE_LIMIT = 100;

    /**
     * Saves a new report, and the Lost report's private details if given,
     * in one transaction.
     */
    public int create(Item item, String privateDetails) {
        String sql = "INSERT INTO items (user_id, type, title, category, description, colour, location, "
                + "location_specified, location_details, incident_date, incident_start_time, incident_end_time, "
                + "image_path, status, is_complete, finder_handover, handover_recipient, handover_date, "
                + "handover_time, handover_declared_at, custody_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, item.getUserId());
                ps.setString(2, item.getType().name());
                ps.setString(3, item.getTitle());
                ps.setString(4, item.getCategory().name());
                setNullableString(ps, 5, item.getDescription());
                ps.setString(6, item.getColour().name());
                ps.setString(7, item.getLocation().name());
                setNullableString(ps, 8, item.getLocationSpecified());
                setNullableString(ps, 9, item.getLocationDetails());
                ps.setDate(10, Date.valueOf(item.getIncidentDate()));
                setNullableTime(ps, 11, item.getIncidentStartTime());
                setNullableTime(ps, 12, item.getIncidentEndTime());
                setNullableString(ps, 13, item.getImagePath());
                ps.setString(14, item.getStatus().name());
                ps.setBoolean(15, item.isComplete());
                setNullableString(ps, 16, item.getFinderHandover() == null ? null : item.getFinderHandover().name());
                setNullableString(ps, 17, item.getHandoverRecipient());
                setNullableDate(ps, 18, item.getHandoverDate());
                setNullableTime(ps, 19, item.getHandoverTime());
                ps.setTimestamp(20, item.isFinderDeclaredHandover() ? new Timestamp(System.currentTimeMillis()) : null);
                setNullableString(ps, 21, item.getCustodyStatus() == null ? null : item.getCustodyStatus().name());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("No id generated for new item");
                    item.setId(keys.getInt(1));
                }
            }
            if (privateDetails != null) {
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO item_private_details (item_id, details) VALUES (?, ?)")) {
                    ps.setInt(1, item.getId());
                    ps.setString(2, privateDetails);
                    ps.executeUpdate();
                }
            }
            con.commit();
            return item.getId();
        } catch (SQLException e) {
            throw fail("create item", e);
        }
    }

    /**
     * The finder completes or corrects their own Found report. The conditions
     * make sure only the reporter can do it, and only before the office has
     * officially received the item. A changed handover declaration goes back
     * to AWAITING so the office checks it again.
     * @return true if a row was updated
     */
    public boolean updateFoundReport(Item item, boolean declarationChanged) {
        String sql = "UPDATE items SET title = ?, category = ?, description = ?, colour = ?, location = ?, "
                + "location_specified = ?, location_details = ?, incident_date = ?, incident_start_time = ?, "
                + "incident_end_time = ?, image_path = ?, is_complete = ?, finder_handover = ?, "
                + "handover_recipient = ?, handover_date = ?, handover_time = ?"
                + (declarationChanged ? ", handover_declared_at = ?, custody_status = 'AWAITING'" : "")
                + " WHERE id = ? AND user_id = ? AND type = 'FOUND' AND status = 'OPEN' "
                + "AND COALESCE(custody_status, 'AWAITING') <> 'RECEIVED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, item.getTitle());
            ps.setString(i++, item.getCategory().name());
            setNullableString(ps, i++, item.getDescription());
            ps.setString(i++, item.getColour().name());
            ps.setString(i++, item.getLocation().name());
            setNullableString(ps, i++, item.getLocationSpecified());
            setNullableString(ps, i++, item.getLocationDetails());
            ps.setDate(i++, Date.valueOf(item.getIncidentDate()));
            setNullableTime(ps, i++, item.getIncidentStartTime());
            setNullableTime(ps, i++, item.getIncidentEndTime());
            setNullableString(ps, i++, item.getImagePath());
            ps.setBoolean(i++, item.isComplete());
            setNullableString(ps, i++, item.getFinderHandover() == null ? null : item.getFinderHandover().name());
            setNullableString(ps, i++, item.getHandoverRecipient());
            setNullableDate(ps, i++, item.getHandoverDate());
            setNullableTime(ps, i++, item.getHandoverTime());
            if (declarationChanged) {
                ps.setTimestamp(i++, item.isFinderDeclaredHandover() ? new Timestamp(System.currentTimeMillis()) : null);
            }
            ps.setInt(i++, item.getId());
            ps.setInt(i, item.getUserId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw fail("update found report", e);
        }
    }

    public Item findById(int id) {
        try (Connection con = DBConnection.getConnection()) {
            return findById(con, id);
        } catch (SQLException e) {
            throw fail("find item", e);
        }
    }

    /** Reads a report on the caller's connection (inside a transaction). */
    public Item findById(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + "WHERE i.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * Locks one report row until the caller's transaction ends, then reads it.
     * Admin decisions on the same item therefore run one after another: the
     * second waits here and then sees what the first committed.
     * Call it before any other read in the transaction (InnoDB takes the
     * transaction's snapshot at the first plain read).
     */
    public Item lockAndFind(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM items WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
            }
        }
        return findById(con, id);
    }

    /** All reports created by one user, newest first ("My Reports"). */
    public List<Item> findByUser(int userId) {
        String sql = SELECT + "WHERE i.user_id = ? ORDER BY i.created_at DESC, i.id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return mapAll(ps);
        } catch (SQLException e) {
            throw fail("list user's items", e);
        }
    }

    /** All OPEN reports of one type: the candidate pool for the matching algorithm. */
    public List<Item> findOpenByType(ItemType type) {
        String sql = SELECT + "WHERE i.type = ? AND i.status = 'OPEN'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, type.name());
            return mapAll(ps);
        } catch (SQLException e) {
            throw fail("list open items", e);
        }
    }

    /** Most recent OPEN reports on campus (dashboard feed). */
    public List<Item> findRecentOpen(int limit) {
        String sql = SELECT + "WHERE i.status = 'OPEN' ORDER BY i.created_at DESC, i.id DESC LIMIT ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            return mapAll(ps);
        } catch (SQLException e) {
            throw fail("list recent items", e);
        }
    }

    /**
     * Browse / search. The WHERE clause is built from whichever filters are set,
     * but values are still bound as parameters - never concatenated into the SQL.
     */
    public List<Item> search(ItemFilter filter) {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (filter.getType() != null) {
            sql.append("AND i.type = ? ");
            params.add(filter.getType().name());
        }
        if (filter.getCategory() != null) {
            sql.append("AND i.category = ? ");
            params.add(filter.getCategory().name());
        }
        if (filter.getLocation() != null) {
            sql.append("AND i.location = ? ");
            params.add(filter.getLocation().name());
        }
        if (filter.getStatus() != null) {
            sql.append("AND i.status = ? ");
            params.add(filter.getStatus().name());
        }
        if (filter.getKeyword() != null) {
            sql.append("AND (i.title LIKE ? ESCAPE '!' OR i.description LIKE ? ESCAPE '!' "
                    + "OR i.location_details LIKE ? ESCAPE '!' OR i.location_specified LIKE ? ESCAPE '!') ");
            String like = "%" + escapeLike(filter.getKeyword()) + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append("ORDER BY i.created_at DESC, i.id DESC LIMIT ").append(BROWSE_LIMIT);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, (String) params.get(i));
            }
            return mapAll(ps);
        } catch (SQLException e) {
            throw fail("search items", e);
        }
    }

    /**
     * Changes the status of a report. The user_id condition guarantees that
     * users can only change their own reports.
     * @return true if a row was updated
     */
    public boolean updateStatus(int itemId, int ownerId, ItemStatus status) {
        String sql = "UPDATE items SET status = ? WHERE id = ? AND user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, itemId);
            ps.setInt(3, ownerId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw fail("update item status", e);
        }
    }

    /** Counts a user's reports grouped by type and status, keyed like "LOST_OPEN". */
    public Map<String, Integer> countByUser(int userId) {
        String sql = "SELECT type, status, COUNT(*) AS n FROM items WHERE user_id = ? GROUP BY type, status";
        Map<String, Integer> counts = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("type") + "_" + rs.getString("status"), rs.getInt("n"));
                }
            }
            return counts;
        } catch (SQLException e) {
            throw fail("count user's items", e);
        }
    }

    /** Campus-wide counts of OPEN reports, keyed by type ("LOST", "FOUND"), plus "RESOLVED". */
    public Map<String, Integer> campusCounts() {
        String sql = "SELECT CASE WHEN status = 'OPEN' THEN type ELSE status END AS k, COUNT(*) AS n "
                + "FROM items GROUP BY k";
        return countQuery(sql, "count campus items");
    }

    // ------------------------------------------------------------------
    //  Admin module
    // ------------------------------------------------------------------

    /** Found reports the office has not received yet, those the finder says were handed over first. */
    public List<Item> findAwaitingCustody() {
        String sql = SELECT + "WHERE i.type = 'FOUND' AND i.status = 'OPEN' AND COALESCE(i.custody_status, 'AWAITING') <> 'RECEIVED' "
                + "ORDER BY (i.finder_handover = 'HANDED_OVER') DESC, i.created_at ASC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return mapAll(ps);
        } catch (SQLException e) {
            throw fail("list items awaiting custody", e);
        }
    }

    /** The Lost report owner's private identifying details, or null. Admin module only. */
    public String findPrivateDetails(int itemId) {
        String sql = "SELECT details FROM item_private_details WHERE item_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw fail("read private details", e);
        }
    }

    /** True when the Lost report has private details on record (without reading them). */
    public boolean hasPrivateDetails(int itemId) {
        String sql = "SELECT 1 FROM item_private_details WHERE item_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw fail("check private details", e);
        }
    }

    /**
     * Records the administrator's custody decision for a FOUND item.
     * Part of a larger transaction, so it uses the caller's connection.
     * The finder's own declaration columns are never touched.
     */
    public boolean setCustody(Connection con, int itemId, CustodyStatus status, int adminId, String note)
            throws SQLException {
        String sql = "UPDATE items SET custody_status = ?, custody_verified_by = ?, custody_verified_at = CURRENT_TIMESTAMP, "
                + "custody_note = ? WHERE id = ? AND type = 'FOUND'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, adminId);
            setNullableString(ps, 3, note);
            ps.setInt(4, itemId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Administrator changes a report's status (moderation or resolving a claim), on the caller's connection. */
    public boolean adminSetStatus(Connection con, int itemId, ItemStatus status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE items SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setInt(2, itemId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Admin dashboard numbers: reports by type and status, incomplete, and awaiting custody. */
    public Map<String, Integer> adminCounts() {
        String sql = "SELECT CONCAT(type, '_', status) AS k, COUNT(*) AS n FROM items GROUP BY type, status "
                + "UNION ALL SELECT 'INCOMPLETE', COUNT(*) FROM items WHERE is_complete = 0 AND status = 'OPEN' "
                + "UNION ALL SELECT 'AWAITING_CUSTODY', COUNT(*) FROM items "
                + "WHERE type = 'FOUND' AND status = 'OPEN' AND COALESCE(custody_status, 'AWAITING') <> 'RECEIVED' "
                + "UNION ALL SELECT 'DECLARED_HANDOVER', COUNT(*) FROM items "
                + "WHERE type = 'FOUND' AND status = 'OPEN' AND custody_status = 'AWAITING' AND finder_handover = 'HANDED_OVER' "
                + "UNION ALL SELECT 'IN_CUSTODY', COUNT(*) FROM items "
                + "WHERE type = 'FOUND' AND status = 'OPEN' AND custody_status = 'RECEIVED'";
        return countQuery(sql, "count items for admin");
    }

    private Map<String, Integer> countQuery(String sql, String action) {
        Map<String, Integer> counts = new HashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString(1), rs.getInt(2));
            }
            return counts;
        } catch (SQLException e) {
            throw fail(action, e);
        }
    }

    private List<Item> mapAll(PreparedStatement ps) throws SQLException {
        List<Item> items = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(map(rs));
            }
        }
        return items;
    }

    /** Converts the current ResultSet row into an Item bean. */
    private Item map(ResultSet rs) throws SQLException {
        Item item = new Item();
        item.setId(rs.getInt("id"));
        item.setUserId(rs.getInt("user_id"));
        item.setType(ItemType.fromString(rs.getString("type")));
        item.setTitle(rs.getString("title"));
        Category category = Category.fromString(rs.getString("category"));
        item.setCategory(category != null ? category : Category.OTHER);
        item.setDescription(rs.getString("description"));
        Colour colour = Colour.fromString(rs.getString("colour"));
        item.setColour(colour != null ? colour : Colour.OTHER);
        CampusLocation location = CampusLocation.fromString(rs.getString("location"));
        item.setLocation(location != null ? location : CampusLocation.OTHER);
        item.setLocationSpecified(rs.getString("location_specified"));
        item.setLocationDetails(rs.getString("location_details"));
        item.setIncidentDate(toDate(rs.getDate("incident_date")));
        item.setIncidentStartTime(toTime(rs.getTime("incident_start_time")));
        item.setIncidentEndTime(toTime(rs.getTime("incident_end_time")));
        item.setImagePath(rs.getString("image_path"));
        item.setStatus(ItemStatus.fromString(rs.getString("status")));
        item.setComplete(rs.getBoolean("is_complete"));
        item.setFinderHandover(FinderHandover.fromString(rs.getString("finder_handover")));
        item.setHandoverRecipient(rs.getString("handover_recipient"));
        item.setHandoverDate(toDate(rs.getDate("handover_date")));
        item.setHandoverTime(toTime(rs.getTime("handover_time")));
        Timestamp declared = rs.getTimestamp("handover_declared_at");
        item.setHandoverDeclaredAt(declared == null ? null : declared.toLocalDateTime());
        item.setCustodyStatus(CustodyStatus.fromString(rs.getString("custody_status")));
        int verifier = rs.getInt("custody_verified_by");
        item.setCustodyVerifiedBy(rs.wasNull() ? null : verifier);
        item.setCustodyVerifiedByName(rs.getString("verifier_name"));
        Timestamp verified = rs.getTimestamp("custody_verified_at");
        item.setCustodyVerifiedAt(verified == null ? null : verified.toLocalDateTime());
        item.setCustodyNote(rs.getString("custody_note"));
        Timestamp created = rs.getTimestamp("created_at");
        item.setCreatedAt(created == null ? null : created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        item.setUpdatedAt(updated == null ? null : updated.toLocalDateTime());
        item.setReporterName(rs.getString("reporter_name"));
        return item;
    }

    private static LocalDate toDate(Date date) {
        return date == null ? null : date.toLocalDate();
    }

    private static LocalTime toTime(Time time) {
        return time == null ? null : time.toLocalTime();
    }

    /** Escapes LIKE wildcards so a search for "100%" matches literally. '!' is the escape char. */
    private static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value);
    }

    private static void setNullableDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) ps.setNull(index, Types.DATE);
        else ps.setDate(index, Date.valueOf(value));
    }

    private static void setNullableTime(PreparedStatement ps, int index, LocalTime value) throws SQLException {
        if (value == null) ps.setNull(index, Types.TIME);
        else ps.setTime(index, Time.valueOf(value));
    }

    private static DataAccessException fail(String action, SQLException e) {
        LOG.log(Level.SEVERE, "Database error while trying to " + action, e);
        return new DataAccessException("Database error while trying to " + action, e);
    }
}
