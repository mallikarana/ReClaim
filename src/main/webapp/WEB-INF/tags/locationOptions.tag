<%@ tag body-content="empty" pageEncoding="UTF-8" description="Campus locations as grouped <option> elements" %>
<%@ attribute name="selected" required="false" type="java.lang.String" %>
<%@ attribute name="filter" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
    Writes one <optgroup> per heading (A. Main Gates, B. Academic ...).
    Older zones from before the grouped list are never offered. The only
    exception is the value already selected (an older report being edited),
    so that saving it does not silently change its stored location.
    filter = true (Browse, admin lists): plain place names, without the
    "specify" hint that only the report form uses.
--%>
<c:set var="open" value="${false}"/>
<c:set var="current" value=""/>
<c:forEach var="loc" items="${applicationScope.locations}">
    <c:if test="${not loc.legacy or selected == loc.name}">
        <c:if test="${current != loc.group.label}">
            <c:if test="${open}"><c:out value="</optgroup>" escapeXml="false"/></c:if>
            <c:out value='<optgroup label="${loc.group.label}">' escapeXml="false"/>
            <c:set var="open" value="${true}"/>
            <c:set var="current" value="${loc.group.label}"/>
        </c:if>
        <option value="${loc.name}" ${selected == loc.name ? 'selected' : ''}
                <c:if test="${loc.needsDetail and not filter}">data-needs-detail data-detail-hint="${loc.detailHint}"</c:if>>${loc.label}${loc.needsDetail and not filter ? ' — specify' : ''}</option>
    </c:if>
</c:forEach>
<c:if test="${open}"><c:out value="</optgroup>" escapeXml="false"/></c:if>
