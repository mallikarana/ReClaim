<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Report #${item.id}"/>
<c:set var="adminTab" value="${item.found and not item.custodyVerified ? 'custody' : 'reports'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module · Report #${item.id}</p><h1><c:out value="${item.title}"/></h1></div>
        <div class="page-head__actions"><a class="btn btn--ghost btn--sm" href="${ctx}/item?id=${item.id}">Public view</a></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <div class="admin-columns">
        <article class="card admin-panel">
            <div class="detail__badges">
                <span class="badge badge--${item.lost ? 'lost' : 'found'}">${item.type.label}</span>
                <span class="badge badge--status-${item.status}">${item.status.label}</span>
                <c:if test="${not item.complete}"><span class="badge badge--incomplete">Incomplete</span></c:if>
            </div>
            <c:if test="${item.hasImage}"><img class="admin-photo" src="${ctx}/uploads/${item.imagePath}" alt="Photo of the item"></c:if>
            <p><c:out value="${empty item.description ? '(no description yet)' : item.description}"/></p>
            <dl class="facts">
                <div><dt>Category</dt><dd>${item.category.label}</dd></div>
                <div><dt>Colour</dt><dd>${item.colour.label}</dd></div>
                <div><dt>Location</dt><dd><c:out value="${item.locationDisplay}"/><c:if test="${not empty item.locationDetails}"><br><span class="muted small"><c:out value="${item.locationDetails}"/></span></c:if></dd></div>
                <div><dt>${item.lost ? 'Date lost' : 'Date found'}</dt><dd>${item.incidentDateFormatted}<c:if test="${item.hasTimeRange}"><br><span class="small muted">${item.incidentTimeRange}</span></c:if></dd></div>
                <div><dt>Reporter</dt><dd><c:out value="${reporter.fullName}"/><br><span class="small muted"><c:out value="${reporter.email}"/><c:if test="${not empty reporter.phone}"> · <c:out value="${reporter.phone}"/></c:if></span></dd></div>
                <div><dt>Reported</dt><dd>${item.createdAtFormatted}</dd></div>
            </dl>

            <c:if test="${item.lost}">
                <div class="private-box">
                    <h3><ui:icon name="lock" size="16"/> Owner's private identifying details</h3>
                    <c:choose>
                        <c:when test="${empty privateDetails}"><p class="muted small">None given.</p></c:when>
                        <c:otherwise><p><c:out value="${privateDetails}"/></p></c:otherwise>
                    </c:choose>
                    <p class="small muted">Administrators only. Use it to check a claimant's knowledge; never share it.</p>
                </div>
            </c:if>

            <c:if test="${item.status != 'RESOLVED'}">
                <form action="${ctx}/admin/item/status" method="post" class="admin-form" data-validate novalidate>
                    <ui:csrf/><input type="hidden" name="id" value="${item.id}">
                    <h3>Moderation</h3>
                    <div class="field"><label for="reason">Reason <span class="req">*</span></label>
                        <input type="text" id="reason" name="reason" required minlength="5" maxlength="255" placeholder="e.g. Duplicate of report #12"></div>
                    <c:choose>
                        <c:when test="${item.status == 'OPEN'}"><button class="btn btn--ghost btn--sm" name="status" value="CLOSED" type="submit">Close report</button></c:when>
                        <c:otherwise><button class="btn btn--secondary btn--sm" name="status" value="OPEN" type="submit">Re-open report</button></c:otherwise>
                    </c:choose>
                </form>
            </c:if>
        </article>

        <c:if test="${item.found}">
            <article class="card admin-panel">
                <h2><ui:icon name="shield" size="18"/> Official custody</h2>
                <h3>Finder's declaration</h3>
                <c:choose>
                    <c:when test="${item.finderDeclaredHandover}">
                        <p>Handed over to <b><c:out value="${item.handoverRecipient}"/></b> on ${item.handoverDateFormatted} at ${item.handoverTimeFormatted}.
                            <br><span class="small muted">Declared ${item.handoverDeclaredAtFormatted}</span></p>
                    </c:when>
                    <c:when test="${item.finderHandover == 'NOT_YET'}"><p>The finder has not handed it over yet.</p></c:when>
                    <c:otherwise><p class="muted">No declaration given yet.</p></c:otherwise>
                </c:choose>
                <h3>Office record</h3>
                <p><span class="badge ${item.custodyVerified ? 'badge--custody' : 'badge--pending'}">${item.custodyStatus.label}</span>
                    <c:if test="${not empty item.custodyVerifiedAt}"><br><span class="small">By <c:out value="${item.custodyVerifiedByName}"/>, ${item.custodyVerifiedAtFormatted}</span></c:if>
                    <c:if test="${not empty item.custodyNote}"><br><span class="small">Note: <c:out value="${item.custodyNote}"/></span></c:if></p>

                <c:if test="${item.open and not item.custodyVerified}">
                    <form action="${ctx}/admin/item/custody" method="post" class="admin-form">
                        <ui:csrf/><input type="hidden" name="id" value="${item.id}">
                        <div class="field"><label for="note">Note <span class="optional">(required to reject)</span></label>
                            <input type="text" id="note" name="note" maxlength="255" placeholder="e.g. Received at the front desk by Mr. Sharma; matches the photo"></div>
                        <div class="form-actions">
                            <button class="btn btn--found btn--sm" type="submit" name="action" value="confirm"
                                    data-confirm-click="Confirm that the office has physically received this item?"><ui:icon name="check" size="14"/> Confirm physical receipt</button>
                            <c:if test="${item.finderDeclaredHandover and item.custodyStatus == 'AWAITING'}">
                                <button class="btn btn--ghost btn--sm" type="submit" name="action" value="reject"><ui:icon name="x-circle" size="14"/> Declaration not confirmed</button>
                            </c:if>
                        </div>
                    </form>
                </c:if>

                <h3>Claims</h3>
                <c:choose>
                    <c:when test="${empty claims}"><p class="muted small">No claims.</p></c:when>
                    <c:otherwise>
                        <table class="table">
                            <tbody>
                            <c:forEach var="c" items="${claims}">
                                <tr><td>#${c.id}</td><td><c:out value="${c.claimantName}"/></td>
                                    <td><span class="badge badge--claim-${c.status}">${c.status.label}</span></td>
                                    <td><a class="btn btn--secondary btn--xs" href="${ctx}/admin/claim?id=${c.id}">Review</a></td></tr>
                            </c:forEach>
                            </tbody>
                        </table>
                    </c:otherwise>
                </c:choose>
            </article>
        </c:if>
    </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
