<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="My claims"/>
<c:set var="activeNav" value="claims"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head">
        <div>
            <p class="eyebrow">My claims</p>
            <h1>Items you have claimed</h1>
            <p class="muted">To complete a claim, visit the Lost &amp; Found / Administration office with proof of ownership
                (a bill, receipt, identifying details or other evidence). An administrator verifies it and makes the final decision.</p>
        </div>
    </div>

    <c:choose>
        <c:when test="${empty claims}">
            <div class="empty card">
                <ui:icon name="help" size="32"/>
                <h3>No claims yet</h3>
                <p class="muted">Recognise something in <a href="${ctx}/items?type=FOUND">found items</a>? Open it and submit a claim.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div class="card table-wrap">
                <table class="table">
                    <thead><tr><th>Claim</th><th>Found item</th><th>Submitted</th><th>Status</th><th>Office decision</th><th></th></tr></thead>
                    <tbody>
                    <c:forEach var="c" items="${claims}">
                        <tr>
                            <td>#${c.id}</td>
                            <td><a href="${ctx}/item?id=${c.itemId}"><c:out value="${c.itemTitle}"/></a></td>
                            <td>${c.createdAtFormatted}</td>
                            <td><span class="badge badge--claim-${c.status}">${c.status.label}</span></td>
                            <td class="small"><c:out value="${c.decisionNote}"/><c:if test="${not empty c.decidedAt}"><br><span class="muted">${c.decidedAtFormatted}</span></c:if></td>
                            <td>
                                <c:if test="${c.pending}">
                                    <form action="${ctx}/claims/withdraw" method="post" class="inline-form" data-confirm="Withdraw this claim?">
                                        <ui:csrf/><input type="hidden" name="id" value="${c.id}">
                                        <button type="submit" class="btn btn--ghost btn--xs">Withdraw</button>
                                    </form>
                                </c:if>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
