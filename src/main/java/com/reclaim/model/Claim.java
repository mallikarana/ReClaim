package com.reclaim.model;

import com.reclaim.util.DateUtil;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * JavaBean for a row of the {@code claims} table: someone believes a FOUND
 * item is theirs. Only an administrator approves or rejects it, after
 * checking ownership evidence at the office.
 *
 * privateDetails is filled in only by the admin module's queries; queries for
 * claimants and finders leave it null so it can never reach their pages.
 */
public class Claim implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int itemId;
    private int claimantId;
    private Integer lostItemId;
    private String explanation;
    private String privateDetails;
    private ClaimStatus status;
    private Integer decidedBy;
    private String decidedByName;
    private LocalDateTime decidedAt;
    private String decisionNote;
    private String evidenceChecked;
    private LocalDateTime createdAt;

    // Joined for display
    private String claimantName;
    private String claimantEmail;
    private String itemTitle;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getClaimantId() {
        return claimantId;
    }

    public void setClaimantId(int claimantId) {
        this.claimantId = claimantId;
    }

    public Integer getLostItemId() {
        return lostItemId;
    }

    public void setLostItemId(Integer lostItemId) {
        this.lostItemId = lostItemId;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getPrivateDetails() {
        return privateDetails;
    }

    public void setPrivateDetails(String privateDetails) {
        this.privateDetails = privateDetails;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public void setStatus(ClaimStatus status) {
        this.status = status;
    }

    public boolean isPending() {
        return status == ClaimStatus.PENDING;
    }

    public Integer getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(Integer decidedBy) {
        this.decidedBy = decidedBy;
    }

    public String getDecidedByName() {
        return decidedByName;
    }

    public void setDecidedByName(String decidedByName) {
        this.decidedByName = decidedByName;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getDecidedAtFormatted() {
        return DateUtil.formatDateTime(decidedAt);
    }

    public String getDecisionNote() {
        return decisionNote;
    }

    public void setDecisionNote(String decisionNote) {
        this.decisionNote = decisionNote;
    }

    public String getEvidenceChecked() {
        return evidenceChecked;
    }

    public void setEvidenceChecked(String evidenceChecked) {
        this.evidenceChecked = evidenceChecked;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedAtFormatted() {
        return DateUtil.formatDateTime(createdAt);
    }

    public String getClaimantName() {
        return claimantName;
    }

    public void setClaimantName(String claimantName) {
        this.claimantName = claimantName;
    }

    public String getClaimantEmail() {
        return claimantEmail;
    }

    public void setClaimantEmail(String claimantEmail) {
        this.claimantEmail = claimantEmail;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }
}
