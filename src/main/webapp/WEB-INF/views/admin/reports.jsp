<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="All reports"/>
<c:set var="adminTab" value="reports"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module</p><h1>All reports</h1>
        <p class="muted">Open a report to moderate it, view private details or manage custody (newest 100).</p></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <form action="${ctx}/admin/reports" method="get" class="filters card" role="search">
        <div class="filters__search"><ui:icon name="search" size="18"/>
            <input type="search" name="q" value="${fn:escapeXml(filter.keyword)}" placeholder="Search..." maxlength="100" aria-label="Keyword"></div>
        <div class="filters__selects">
            <select name="type" aria-label="Type" data-autosubmit>
                <option value="">Lost and found</option>
                <option value="LOST" ${filter.type == 'LOST' ? 'selected' : ''}>Lost</option>
                <option value="FOUND" ${filter.type == 'FOUND' ? 'selected' : ''}>Found</option>
            </select>
            <select name="location" aria-label="Location" data-autosubmit>
                <option value="">All locations</option>
                <ui:locationOptions selected="${filter.location.name}" includeLegacy="${true}"/>
            </select>
            <select name="status" aria-label="Status" data-autosubmit>
                <option value="ALL" ${statusParam == 'ALL' ? 'selected' : ''}>Any status</option>
                <option value="OPEN" ${statusParam == 'OPEN' ? 'selected' : ''}>Open</option>
                <option value="RESOLVED" ${statusParam == 'RESOLVED' ? 'selected' : ''}>Resolved</option>
                <option value="CLOSED" ${statusParam == 'CLOSED' ? 'selected' : ''}>Closed</option>
            </select>
        </div>
        <div class="filters__actions"><button type="submit" class="btn btn--primary">Apply</button></div>
    </form>

    <div class="card table-wrap"><table class="table">
        <thead><tr><th>Report</th><th>Type</th><th>Reporter</th><th>Status</th><th>Custody / claims</th><th></th></tr></thead>
        <tbody>
        <c:forEach var="it" items="${items}">
            <tr>
                <td>#${it.id} <c:out value="${it.title}"/><c:if test="${not it.complete}"> <span class="badge badge--incomplete">Incomplete</span></c:if>
                    <br><span class="small muted">${it.incidentDateFormatted} · <c:out value="${it.locationDisplay}"/></span></td>
                <td><span class="badge badge--${it.lost ? 'lost' : 'found'}">${it.type.label}</span></td>
                <td><c:out value="${it.reporterName}"/></td>
                <td><span class="badge badge--status-${it.status}">${it.status.label}</span></td>
                <td class="small"><c:if test="${it.found}">${it.custodyStatus.label}<c:if test="${pendingCounts[it.id] > 0}"><br>${pendingCounts[it.id]} pending claim(s)</c:if></c:if></td>
                <td><a class="btn btn--secondary btn--xs" href="${ctx}/admin/item?id=${it.id}">Open</a></td>
            </tr>
        </c:forEach>
        <c:if test="${empty items}"><tr><td colspan="6" class="muted">No reports match.</td></tr></c:if>
        </tbody></table></div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
