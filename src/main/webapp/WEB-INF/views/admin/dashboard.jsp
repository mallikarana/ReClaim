<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Admin dashboard"/>
<c:set var="adminTab" value="dashboard"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head">
        <div>
            <p class="eyebrow">Admin module</p>
            <h1>Lost &amp; Found office</h1>
            <p class="muted">Confirm handovers, verify ownership and keep the reports and accounts in order.</p>
        </div>
    </div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <section class="stats">
        <a class="stat card" href="${ctx}/admin/custody">
            <span class="stat__icon stat__icon--found"><ui:icon name="package" size="20"/></span>
            <span class="stat__value">${empty counts.AWAITING_CUSTODY ? 0 : counts.AWAITING_CUSTODY}</span>
            <span class="stat__label">Found items awaiting handover (${empty counts.DECLARED_HANDOVER ? 0 : counts.DECLARED_HANDOVER} declared)</span>
        </a>
        <a class="stat card" href="${ctx}/admin/claims?status=PENDING">
            <span class="stat__icon stat__icon--match"><ui:icon name="help" size="20"/></span>
            <span class="stat__value">${empty counts.CLAIMS_PENDING ? 0 : counts.CLAIMS_PENDING}</span>
            <span class="stat__label">Claims pending verification</span>
        </a>
        <a class="stat card" href="${ctx}/admin/reports?status=OPEN">
            <span class="stat__icon stat__icon--lost"><ui:icon name="shield" size="20"/></span>
            <span class="stat__value">${empty counts.IN_CUSTODY ? 0 : counts.IN_CUSTODY}</span>
            <span class="stat__label">Items held by the office</span>
        </a>
        <a class="stat card" href="${ctx}/admin/users">
            <span class="stat__icon stat__icon--resolved"><ui:icon name="user" size="20"/></span>
            <span class="stat__value">${(empty counts.USERS_USER ? 0 : counts.USERS_USER) + (empty counts.USERS_ADMIN ? 0 : counts.USERS_ADMIN)}</span>
            <span class="stat__label">Active accounts (${empty counts.USERS_INACTIVE ? 0 : counts.USERS_INACTIVE} deactivated)</span>
        </a>
    </section>

    <div class="card admin-summary">
        <span>Open lost: <b>${empty counts.LOST_OPEN ? 0 : counts.LOST_OPEN}</b></span>
        <span>Open found: <b>${empty counts.FOUND_OPEN ? 0 : counts.FOUND_OPEN}</b></span>
        <span>Incomplete found: <b>${empty counts.INCOMPLETE ? 0 : counts.INCOMPLETE}</b></span>
        <span>Resolved: <b>${(empty counts.LOST_RESOLVED ? 0 : counts.LOST_RESOLVED) + (empty counts.FOUND_RESOLVED ? 0 : counts.FOUND_RESOLVED)}</b></span>
        <span>Claims approved: <b>${empty counts.CLAIMS_APPROVED ? 0 : counts.CLAIMS_APPROVED}</b></span>
        <span>Claims rejected: <b>${empty counts.CLAIMS_REJECTED ? 0 : counts.CLAIMS_REJECTED}</b></span>
    </div>

    <div class="admin-columns">
        <section class="section-block">
            <div class="section-head"><h2><ui:icon name="package"/> Awaiting official handover</h2><a href="${ctx}/admin/custody">All</a></div>
            <c:choose>
                <c:when test="${empty custodyQueue}"><div class="empty card"><p class="muted">Nothing is waiting.</p></div></c:when>
                <c:otherwise>
                    <div class="card table-wrap"><table class="table">
                        <thead><tr><th>Report</th><th>Finder's declaration</th><th></th></tr></thead>
                        <tbody>
                        <c:forEach var="it" items="${custodyQueue}" end="5">
                            <tr><td>#${it.id} <c:out value="${it.title}"/></td>
                                <td>${empty it.finderHandover ? 'Not given' : it.finderHandover.label}</td>
                                <td><a class="btn btn--secondary btn--xs" href="${ctx}/admin/item?id=${it.id}">Open</a></td></tr>
                        </c:forEach>
                        </tbody></table></div>
                </c:otherwise>
            </c:choose>
        </section>
        <section class="section-block">
            <div class="section-head"><h2><ui:icon name="help"/> Claims pending</h2><a href="${ctx}/admin/claims?status=PENDING">All</a></div>
            <c:choose>
                <c:when test="${empty pendingClaims}"><div class="empty card"><p class="muted">No pending claims.</p></div></c:when>
                <c:otherwise>
                    <div class="card table-wrap"><table class="table">
                        <thead><tr><th>Claim</th><th>Item</th><th>Claimant</th><th></th></tr></thead>
                        <tbody>
                        <c:forEach var="c" items="${pendingClaims}" end="5">
                            <tr><td>#${c.id}</td><td><c:out value="${c.itemTitle}"/></td><td><c:out value="${c.claimantName}"/></td>
                                <td><a class="btn btn--secondary btn--xs" href="${ctx}/admin/claim?id=${c.id}">Review</a></td></tr>
                        </c:forEach>
                        </tbody></table></div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>

    <section class="section-block">
        <div class="section-head"><h2><ui:icon name="list"/> Recent administrative actions</h2><a href="${ctx}/admin/audit">Audit log</a></div>
        <%@ include file="/WEB-INF/views/admin/audit-table.jspf" %>
    </section>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
