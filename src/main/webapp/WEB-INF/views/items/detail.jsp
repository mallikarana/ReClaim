<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="${item.title}"/>
<c:set var="activeNav" value="${owner ? 'my-reports' : 'browse'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <a href="${ctx}${owner ? '/my-reports' : '/items'}" class="back-link"><ui:icon name="arrow-left" size="16"/> ${owner ? 'My reports' : 'Browse'}</a>

    <c:if test="${not item.complete}">
        <div class="custody custody--incomplete" role="status">
            <ui:icon name="edit" size="20"/>
            <div><b>Incomplete report.</b> The finder published it before all details were available.
                <c:if test="${not item.matchable}">It is not used for matching until a description is added.</c:if>
                <c:if test="${canEdit}"><a href="${ctx}/report/edit?id=${item.id}">Complete it now</a>.</c:if></div>
        </div>
    </c:if>
    <ui:custodyNotice item="${item}"/>

    <article class="detail card ${item.lost ? 'is-lost' : 'is-found'}">
        <div class="detail__media">
            <c:choose>
                <c:when test="${item.hasImage}">
                    <img src="${ctx}/uploads/${item.imagePath}" alt="Photo of ${fn:escapeXml(item.title)}">
                </c:when>
                <c:otherwise>
                    <div class="detail__placeholder">
                        <ui:icon name="${item.lost ? 'help' : 'package'}" size="64"/>
                        <span>No photo provided</span>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
        <div class="detail__body">
            <div class="detail__badges">
                <span class="badge badge--${item.lost ? 'lost' : 'found'}">${item.type.label}</span>
                <span class="badge badge--status-${item.status}">${item.status.label}</span>
                <c:if test="${not item.complete}"><span class="badge badge--incomplete">Incomplete</span></c:if>
                <span class="muted small">Report #${item.id}</span>
            </div>
            <h1 class="detail__title"><c:out value="${item.title}"/></h1>
            <p class="detail__desc">
                <c:choose>
                    <c:when test="${not empty item.description}"><c:out value="${item.description}"/></c:when>
                    <c:otherwise><span class="muted">No description yet.</span></c:otherwise>
                </c:choose>
            </p>

            <dl class="facts">
                <div><dt><ui:icon name="tag" size="16"/> Category</dt><dd>${item.category.label}</dd></div>
                <div><dt><ui:icon name="droplet" size="16"/> Colour</dt><dd><span class="swatch" style="background:${item.colour.swatch}"></span> ${item.colour.label}</dd></div>
                <div><dt><ui:icon name="map-pin" size="16"/> Location</dt>
                    <dd><c:out value="${item.locationDisplay}"/><c:if test="${not empty item.locationDetails}"><br><span class="muted small"><c:out value="${item.locationDetails}"/></span></c:if></dd></div>
                <div><dt><ui:icon name="calendar" size="16"/> ${item.lost ? 'Date lost' : 'Date found'}</dt>
                    <dd>${item.incidentDateFormatted}<c:if test="${item.hasTimeRange}"><br><span class="muted small">approx. ${item.incidentTimeRange}</span></c:if></dd></div>
                <div><dt><ui:icon name="user" size="16"/> Reported by</dt><dd><c:out value="${owner ? 'You' : item.reporterName}"/></dd></div>
                <div><dt><ui:icon name="clock" size="16"/> Reported</dt><dd>${item.createdAtFormatted}</dd></div>
                <c:if test="${item.found}">
                    <div><dt><ui:icon name="shield" size="16"/> Official custody</dt><dd>${empty item.custodyStatus ? 'Awaiting handover' : item.custodyStatus.label}</dd></div>
                    <div><dt><ui:icon name="package" size="16"/> Finder's declaration</dt>
                        <dd>${empty item.finderHandover ? 'Not given yet' : item.finderHandover.label}</dd></div>
                </c:if>
            </dl>

            <c:choose>
                <c:when test="${owner}">
                    <c:if test="${item.found and item.finderDeclaredHandover}">
                        <p class="small muted declared">You declared handing it to <b><c:out value="${item.handoverRecipient}"/></b>
                            on ${item.handoverDateFormatted} at ${item.handoverTimeFormatted}.</p>
                    </c:if>
                    <c:if test="${item.found and not empty item.custodyNote and item.custodyStatus == 'DECLARATION_REJECTED'}">
                        <p class="small field__error">Office note: <c:out value="${item.custodyNote}"/></p>
                    </c:if>
                    <c:if test="${item.found and pendingClaimCount > 0}">
                        <p class="small"><ui:icon name="info" size="14"/> ${pendingClaimCount} ${pendingClaimCount == 1 ? 'person has' : 'people have'}
                            claimed this item. The Lost &amp; Found office verifies ownership and decides; you don't need to do anything.</p>
                    </c:if>
                    <div class="owner-actions">
                        <c:if test="${canEdit}">
                            <a href="${ctx}/report/edit?id=${item.id}" class="btn btn--primary btn--sm"><ui:icon name="edit" size="14"/> ${item.complete ? 'Edit / update handover' : 'Complete report'}</a>
                        </c:if>
                        <c:choose>
                            <c:when test="${item.found and item.custodyVerified}">
                                <span class="muted small">The Lost &amp; Found office now holds this item and manages its return.</span>
                            </c:when>
                            <c:otherwise>
                                <span class="muted small">Update status:</span>
                                <c:if test="${item.lost and item.status != 'RESOLVED'}">
                                    <form action="${ctx}/item/status" method="post" class="inline-form">
                                        <ui:csrf/><input type="hidden" name="id" value="${item.id}"><input type="hidden" name="status" value="RESOLVED">
                                        <button class="btn btn--found btn--sm" type="submit"><ui:icon name="check" size="14"/> I got it back</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.status != 'CLOSED' and item.status != 'RESOLVED'}">
                                    <form action="${ctx}/item/status" method="post" class="inline-form" data-confirm="Close this report? It will no longer be matched.">
                                        <ui:csrf/><input type="hidden" name="id" value="${item.id}"><input type="hidden" name="status" value="CLOSED">
                                        <button class="btn btn--ghost btn--sm" type="submit"><ui:icon name="x-circle" size="14"/> Close report</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.status != 'OPEN' and (item.lost or item.status == 'CLOSED')}">
                                    <form action="${ctx}/item/status" method="post" class="inline-form">
                                        <ui:csrf/><input type="hidden" name="id" value="${item.id}"><input type="hidden" name="status" value="OPEN">
                                        <button class="btn btn--secondary btn--sm" type="submit"><ui:icon name="refresh" size="14"/> Re-open</button>
                                    </form>
                                </c:if>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </c:when>
                <c:when test="${item.lost}">
                    <div class="notice">
                        <ui:icon name="info" size="18"/>
                        <div>
                            <b>Have you found this item?</b>
                            <p class="small">Please hand it in to the Lost &amp; Found / Administration office and
                                <a href="${ctx}/report?type=found">report it as found</a>, quoting <b>Report #${item.id}</b>.</p>
                        </div>
                    </div>
                </c:when>
            </c:choose>
        </div>
    </article>

    <%-- Claims: only on found items, for everyone except the finder --%>
    <c:if test="${item.found and not owner}">
        <section class="section-block" id="claim">
            <c:if test="${item.custodyVerified and item.open}">
                <div class="announcement" role="note">
                    <ui:icon name="shield" size="22"/>
                    <div>
                        <b>Think this item belongs to you?</b>
                        <p>Visit the Lost &amp; Found / Administration office with appropriate proof of ownership, such as a bill,
                            receipt, identifying details or other relevant evidence. Final ownership verification and item return
                            are handled by the authorised administrator.</p>
                    </div>
                </div>
            </c:if>
            <c:if test="${not empty myClaim}">
                <div class="notice">
                    <ui:icon name="info" size="18"/>
                    <div>
                        <b>Your claim #${myClaim.id}: ${myClaim.status.label}</b>
                        <p class="small">
                            <c:choose>
                                <c:when test="${myClaim.pending}">Visit the Lost &amp; Found / Administration office with proof of ownership. An administrator will verify it and decide.</c:when>
                                <c:otherwise><c:out value="${myClaim.decisionNote}"/></c:otherwise>
                            </c:choose>
                            <a href="${ctx}/claims">See my claims</a>
                        </p>
                    </div>
                </div>
            </c:if>
            <c:if test="${canClaim}">
                <form action="${ctx}/claims" method="post" class="card form-section claim-form" data-validate novalidate>
                    <ui:csrf/><input type="hidden" name="itemId" value="${item.id}">
                    <h2 class="form-section__title"><ui:icon name="help" size="18"/> Is this yours? Submit a claim</h2>
                    <p class="small muted">A claim does not prove ownership on its own. Matching scores and descriptions only suggest
                        candidates; the administrator decides after checking your evidence at the office.</p>
                    <c:set var="claimErrors" value="${claimDraft.errors}"/>
                    <div class="field ${not empty claimErrors.explanation ? 'has-error' : ''}">
                        <label for="explanation">Why do you believe it is yours? <span class="req">*</span></label>
                        <textarea id="explanation" name="explanation" rows="3" required minlength="10" maxlength="1000"
                                  placeholder="e.g. I lost my black wallet in the CS/IT Block on Monday afternoon"><c:out value="${claimDraft.explanation}"/></textarea>
                        <c:if test="${not empty claimErrors.explanation}"><p class="field__error"><c:out value="${claimErrors.explanation}"/></p></c:if>
                    </div>
                    <div class="field ${not empty claimErrors.privateDetails ? 'has-error' : ''}">
                        <label for="privateDetails">Private identifying details <span class="req">*</span></label>
                        <%-- Refilled only for the user who typed it, from their own session, after a failed submit. --%>
                        <textarea id="privateDetails" name="privateDetails" rows="3" required minlength="10" maxlength="1000"
                                  placeholder="Something only the owner would know: contents, marks, serial number..."><c:out value="${claimDraft.privateDetails}"/></textarea>
                        <c:if test="${not empty claimErrors.privateDetails}"><p class="field__error"><c:out value="${claimErrors.privateDetails}"/></p></c:if>
                        <p class="field__hint"><ui:icon name="lock" size="13"/> Seen only by administrators - never by the finder or other users.</p>
                    </div>
                    <c:if test="${not empty myLostReports}">
                        <div class="field ${not empty claimErrors.lostItemId ? 'has-error' : ''}">
                            <label for="lostItemId">Link one of your Lost reports <span class="optional">(optional)</span></label>
                            <select id="lostItemId" name="lostItemId">
                                <option value="">None</option>
                                <c:forEach var="l" items="${myLostReports}">
                                    <option value="${l.id}" ${claimDraft.lostItemId == l.id ? 'selected' : ''}>#${l.id} <c:out value="${l.title}"/></option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty claimErrors.lostItemId}"><p class="field__error"><c:out value="${claimErrors.lostItemId}"/></p></c:if>
                        </div>
                    </c:if>
                    <div class="form-actions"><button type="submit" class="btn btn--primary">Submit claim</button></div>
                </form>
            </c:if>
        </section>
    </c:if>

    <c:if test="${owner}">
        <section class="section-block">
            <div class="section-head">
                <h2><ui:icon name="zap"/> Potential matches for this report</h2>
            </div>
            <c:choose>
                <c:when test="${not item.open}">
                    <div class="empty card">
                        <ui:icon name="check" size="32"/>
                        <h3>This report is ${fn:toLowerCase(item.status.label)}</h3>
                        <p class="muted">Matching runs only for open reports.</p>
                    </div>
                </c:when>
                <c:when test="${not item.matchable}">
                    <div class="empty card">
                        <ui:icon name="edit" size="32"/>
                        <h3>Add a description to start matching</h3>
                        <p class="muted">Incomplete reports without a description are not compared with lost reports yet.</p>
                    </div>
                </c:when>
                <c:when test="${empty matches}">
                    <div class="empty card">
                        <ui:icon name="link" size="32"/>
                        <h3>No potential matches yet</h3>
                        <p class="muted">We compared your report with every open ${item.lost ? 'found' : 'lost'} report and none scored 40 or more.
                            New reports are checked automatically, so come back later.</p>
                    </div>
                </c:when>
                <c:otherwise>
                    <p class="muted small">${fn:length(matches)} open ${item.lost ? 'found' : 'lost'} ${fn:length(matches) == 1 ? 'report looks' : 'reports look'} similar to yours, best first.</p>
                    <div class="match-list">
                        <c:forEach var="m" items="${matches}">
                            <ui:matchCard match="${m}" viewerId="${authUser.id}"/>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
