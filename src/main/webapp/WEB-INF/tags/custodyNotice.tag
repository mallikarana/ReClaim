<%@ tag body-content="empty" pageEncoding="UTF-8" description="Official handover status of a found report" %>
<%@ attribute name="item" required="true" type="com.reclaim.model.Item" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<%--
    Based only on the custody status an administrator recorded on the server.
    Nothing the finder ticks can switch this to "officially handed over".
--%>
<c:choose>
    <c:when test="${item.found and item.custodyVerified}">
        <div class="custody custody--verified" role="status">
            <ui:icon name="shield" size="20"/>
            <div>
                <b>Officially handed over to the Lost &amp; Found office.</b>
                <p class="small">Receipt confirmed by the administrator on ${item.custodyVerifiedAtFormatted}.</p>
            </div>
        </div>
    </c:when>
    <c:when test="${item.handoverPending}">
        <div class="custody custody--pending" role="status">
            <ui:icon name="clock" size="20"/>
            <div>
                <b>Not yet officially handed over:</b> Please deliver this item to the designated Lost &amp; Found /
                Administration office. Official receipt will be confirmed by the administrator.
                <p class="small">
                    <c:choose>
                        <c:when test="${item.custodyStatus == 'DECLARATION_REJECTED'}">The office could not confirm the finder's handover declaration.</c:when>
                        <c:when test="${item.finderDeclaredHandover}">The finder says it was handed over; the office has not confirmed it yet.</c:when>
                        <c:otherwise>The finder has not handed it over yet.</c:otherwise>
                    </c:choose>
                    <c:if test="${not item.complete}"> This report is still incomplete.</c:if>
                </p>
            </div>
        </div>
    </c:when>
</c:choose>
