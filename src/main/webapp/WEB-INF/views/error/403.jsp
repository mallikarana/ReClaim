<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Access denied"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<div class="container">
    <div class="error-page card">
        <span class="error-page__code">403</span>
        <h1>You don't have access to this page</h1>
        <p class="muted">This area is for authorised administrators of the Lost &amp; Found office.</p>
        <a href="${ctx}/dashboard" class="btn btn--primary"><ui:icon name="home" size="16"/> Back to dashboard</a>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
