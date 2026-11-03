<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Claims"/>
<c:set var="adminTab" value="claims"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module</p><h1>Claims</h1>
        <p class="muted">Review each claim with the claimant at the office, check their evidence, then record the decision.</p></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <nav class="pills-nav">
        <c:forEach var="s" items="${['ALL','PENDING','APPROVED','REJECTED','WITHDRAWN']}">
            <a href="${ctx}/admin/claims${s == 'ALL' ? '' : '?status='.concat(s)}" class="${statusParam == s ? 'active' : ''}">${s == 'ALL' ? 'All' : fn:substring(s,0,1)}${s == 'ALL' ? '' : fn:toLowerCase(fn:substring(s,1,20))}</a>
        </c:forEach>
    </nav>

    <c:choose>
        <c:when test="${empty claims}"><div class="empty card"><p class="muted">No claims here.</p></div></c:when>
        <c:otherwise>
            <div class="card table-wrap"><table class="table">
                <thead><tr><th>Claim</th><th>Found item</th><th>Claimant</th><th>Submitted</th><th>Status</th><th></th></tr></thead>
                <tbody>
                <c:forEach var="c" items="${claims}">
                    <tr><td>#${c.id}</td>
                        <td><a href="${ctx}/admin/item?id=${c.itemId}">#${c.itemId} <c:out value="${c.itemTitle}"/></a></td>
                        <td><c:out value="${c.claimantName}"/><br><span class="small muted"><c:out value="${c.claimantEmail}"/></span></td>
                        <td class="nowrap">${c.createdAtFormatted}</td>
                        <td><span class="badge badge--claim-${c.status}">${c.status.label}</span></td>
                        <td><a class="btn btn--secondary btn--xs" href="${ctx}/admin/claim?id=${c.id}">Review</a></td></tr>
                </c:forEach>
                </tbody></table></div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
