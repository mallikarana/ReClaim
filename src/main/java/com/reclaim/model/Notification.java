package com.reclaim.model;

import com.reclaim.util.DateUtil;

import java.io.Serializable;
import java.time.LocalDateTime;

/** JavaBean for one row of the {@code notifications} table. */
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int userId;
    private NotificationType type;
    private String title;
    private String message;
    /** Path inside the application (e.g. "/item?id=5"), or null. */
    private String link;
    /** "ITEM" or "CLAIM", or null. */
    private String refEntity;
    private Integer refId;
    private String dedupKey;
    private boolean read;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;

    public Notification() {
    }

    public Notification(int userId, NotificationType type, String title, String message, String link,
                        String refEntity, Integer refId, String dedupKey) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.link = link;
        this.refEntity = refEntity;
        this.refId = refId;
        this.dedupKey = dedupKey;
    }

    /** Human-readable reference such as "Report #12" or "Claim #4"; empty when there is none. */
    public String getReference() {
        if (refId == null || refEntity == null) return "";
        return ("CLAIM".equals(refEntity) ? "Claim #" : "Report #") + refId;
    }

    public String getCreatedAtFormatted() {
        return DateUtil.formatDateTime(createdAt);
    }

    public String getTimeAgo() {
        return DateUtil.timeAgo(createdAt);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public NotificationType getType() { return type; }
    public void setType(NotificationType type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public String getRefEntity() { return refEntity; }
    public void setRefEntity(String refEntity) { this.refEntity = refEntity; }
    public Integer getRefId() { return refId; }
    public void setRefId(Integer refId) { this.refId = refId; }
    public String getDedupKey() { return dedupKey; }
    public void setDedupKey(String dedupKey) { this.dedupKey = dedupKey; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getReadAt() { return readAt; }
    public void setReadAt(LocalDateTime readAt) { this.readAt = readAt; }
}
