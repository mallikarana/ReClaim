<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Audit log"/>
<c:set var="adminTab" value="audit"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module</p><h1>Audit log</h1>
        <p class="muted">Every administrative action, who took it and when (newest 200).</p></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>
    <%@ include file="/WEB-INF/views/admin/audit-table.jspf" %>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
