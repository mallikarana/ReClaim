<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Claim #${claim.id}"/>
<c:set var="adminTab" value="claims"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module · Claim #${claim.id}</p>
        <h1>Claim on "<c:out value="${item.title}"/>"</h1>
        <p><span class="badge badge--claim-${claim.status}">${claim.status.label}</span> <span class="muted small">submitted ${claim.createdAtFormatted}</span></p></div></div>

    <%-- One card per verification level, reviewed top to bottom: Level 1 -> Level 2 -> Level 3 --%>
    <div class="claim-levels">
        <article class="card admin-panel claim-level">
            <h2><span class="claim-level__num">1</span> Level 1 · The found item</h2>
            <c:if test="${item.hasImage}"><img class="admin-photo" src="${ctx}/uploads/${item.imagePath}" alt="Photo of the found item"></c:if>
            <p><b><a href="${ctx}/admin/item?id=${item.id}">#${item.id} <c:out value="${item.title}"/></a></b><br>
                <span class="small">${item.category.label} · ${item.colour.label} · <c:out value="${item.locationDisplay}"/> · ${item.incidentDateFormatted}
                    <c:if test="${item.hasTimeRange}">(${item.incidentTimeRange})</c:if></span></p>
            <p class="small"><c:out value="${item.description}"/></p>
            <p><span class="badge ${item.custodyVerified ? 'badge--custody' : 'badge--pending'}">${item.custodyStatus.label}</span>
                <span class="badge badge--status-${item.status}">${item.status.label}</span></p>
            <c:if test="${not item.custodyVerified}">
                <p class="field__error small">The office has not confirmed receiving this item, so the claim cannot be approved yet.
                    <a href="${ctx}/admin/item?id=${item.id}">Confirm receipt first</a>.</p>
            </c:if>
            <c:if test="${not empty lostItem}">
                <h3>Claimant's linked lost report</h3>
                <p class="small"><a href="${ctx}/admin/item?id=${lostItem.id}">#${lostItem.id} <c:out value="${lostItem.title}"/></a> ·
                    ${lostItem.category.label} · ${lostItem.colour.label} · <c:out value="${lostItem.locationDisplay}"/> · ${lostItem.incidentDateFormatted}</p>
            </c:if>
        </article>

        <article class="card admin-panel claim-level">
            <h2><span class="claim-level__num">2</span> Level 2 · Private identifying information</h2>
            <p class="small muted"><ui:icon name="lock" size="13"/> Administrators only. Compare it with the physical item.</p>
            <h3>Claimant</h3>
            <p><c:out value="${claimant.fullName}"/><br><span class="small muted"><c:out value="${claimant.email}"/>
                <c:if test="${not empty claimant.universityId}"> · ID <c:out value="${claimant.universityId}"/></c:if>
                <c:if test="${not empty claimant.phone}"> · <c:out value="${claimant.phone}"/></c:if></span></p>
            <h3>Why they believe it is theirs</h3>
            <p><c:out value="${claim.explanation}"/></p>
            <div class="private-box">
                <h3>Identifying details given with the claim</h3>
                <p><c:out value="${claim.privateDetails}"/></p>
            </div>
            <c:if test="${not empty lostItem}">
                <div class="private-box">
                    <h3>Private details on their lost report</h3>
                    <p><c:out value="${empty lostPrivateDetails ? 'None given.' : lostPrivateDetails}"/></p>
                </div>
            </c:if>
        </article>

        <article class="card admin-panel claim-level">
            <h2><span class="claim-level__num">3</span> Level 3 · Physical verification at the office</h2>
            <c:if test="${not empty claim.decidedAt}">
                <p class="small">Decided by <c:out value="${claim.decidedByName}"/> on ${claim.decidedAtFormatted}:<br>
                    <c:out value="${claim.decisionNote}"/>
                    <c:if test="${not empty claim.evidenceChecked}"><br>Evidence: <c:out value="${claim.evidenceChecked}"/></c:if></p>
            </c:if>
            <c:choose>
                <c:when test="${claim.status == 'WITHDRAWN'}"><p class="muted">The claimant withdrew this claim.</p></c:when>
                <c:otherwise>
                    <form action="${ctx}/admin/claim/decide" method="post" class="admin-form">
                        <ui:csrf/><input type="hidden" name="id" value="${claim.id}">
                        <c:if test="${not claim.pending}"><p class="field__error small">This claim is already decided. A new decision is recorded as an override.</p></c:if>
                        <div class="field"><label for="evidence">Evidence checked <span class="optional">(required to approve)</span></label>
                            <input type="text" id="evidence" name="evidence" maxlength="500" placeholder="e.g. Purchase bill with matching IMEI; lock-screen photo shown"></div>
                        <div class="field"><label for="note">Decision reason <span class="req">*</span></label>
                            <textarea id="note" name="note" rows="2" maxlength="500" required placeholder="e.g. Owner identified the scratch and the case contents; item returned in person"></textarea></div>
                        <div class="form-actions">
                            <c:if test="${claim.status != 'APPROVED'}">
                                <button class="btn btn--found btn--sm" type="submit" name="decision" value="APPROVED"
                                        data-confirm-click="Approve this claim? The item is marked resolved and other pending claims are rejected."><ui:icon name="check" size="14"/> Approve and return item</button>
                            </c:if>
                            <c:if test="${claim.status != 'REJECTED'}">
                                <button class="btn btn--ghost btn--sm" type="submit" name="decision" value="REJECTED"><ui:icon name="x-circle" size="14"/> Reject claim</button>
                            </c:if>
                        </div>
                    </form>
                </c:otherwise>
            </c:choose>
        </article>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
