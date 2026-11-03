<%@ tag body-content="empty" pageEncoding="UTF-8" description="Campus locations as grouped <option> elements" %>
<%@ attribute name="selected" required="false" type="java.lang.String" %>
<%@ attribute name="includeLegacy" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%--
    Writes one <optgroup> per heading (A. Main Gates, B. Academic ...).
    Older zones are listed only for filters (includeLegacy), or when an
    existing report still uses one, so old reports stay selectable.
--%>
<c:set var="open" value="${false}"/>
<c:set var="current" value=""/>
<c:forEach var="loc" items="${applicationScope.locations}">
    <c:if test="${not loc.legacy or includeLegacy or selected == loc.name}">
        <c:if test="${current != loc.group.label}">
            <c:if test="${open}"><c:out value="</optgroup>" escapeXml="false"/></c:if>
            <c:out value='<optgroup label="${loc.group.label}">' escapeXml="false"/>
            <c:set var="open" value="${true}"/>
            <c:set var="current" value="${loc.group.label}"/>
        </c:if>
        <option value="${loc.name}" ${selected == loc.name ? 'selected' : ''}
                <c:if test="${loc.needsDetail}">data-needs-detail data-detail-hint="${loc.detailHint}"</c:if>>${loc.label}${loc.needsDetail ? ' — specify' : ''}</option>
    </c:if>
</c:forEach>
<c:if test="${open}"><c:out value="</optgroup>" escapeXml="false"/></c:if>
