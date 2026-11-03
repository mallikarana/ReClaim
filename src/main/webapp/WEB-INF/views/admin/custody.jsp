<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Custody verification"/>
<c:set var="adminTab" value="custody"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module</p><h1>Found items awaiting official handover</h1>
        <p class="muted">Open a report, inspect the item at the counter and confirm receipt. Reports whose finder declared a handover are listed first.</p></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <c:choose>
        <c:when test="${empty items}"><div class="empty card"><ui:icon name="check" size="32"/><h3>Nothing is waiting</h3></div></c:when>
        <c:otherwise>
            <div class="card table-wrap"><table class="table">
                <thead><tr><th>Report</th><th>Found</th><th>Finder</th><th>Finder's declaration</th><th>Office status</th><th></th></tr></thead>
                <tbody>
                <c:forEach var="it" items="${items}">
                    <tr>
                        <td>#${it.id} <c:out value="${it.title}"/><c:if test="${not it.complete}"> <span class="badge badge--incomplete">Incomplete</span></c:if>
                            <br><span class="muted small">${it.category.label} · <c:out value="${it.locationDisplay}"/></span></td>
                        <td class="nowrap">${it.incidentDateFormatted}</td>
                        <td><c:out value="${it.reporterName}"/></td>
                        <td class="small">
                            <c:choose>
                                <c:when test="${it.finderDeclaredHandover}">Handed to <b><c:out value="${it.handoverRecipient}"/></b><br>${it.handoverDateFormatted} ${it.handoverTimeFormatted}</c:when>
                                <c:when test="${it.finderHandover == 'NOT_YET'}">Not handed over yet</c:when>
                                <c:otherwise><span class="muted">Not given</span></c:otherwise>
                            </c:choose>
                        </td>
                        <td><span class="badge badge--pending">${it.custodyStatus.label}</span></td>
                        <td><a class="btn btn--primary btn--xs" href="${ctx}/admin/item?id=${it.id}">Inspect</a></td>
                    </tr>
                </c:forEach>
                </tbody></table></div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
