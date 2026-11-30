<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="Notifications"/>
<c:set var="activeNav" value="notifications"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container container--narrow">
    <div class="page-head">
        <div>
            <p class="eyebrow">Notifications</p>
            <h1>Your notifications</h1>
            <p class="muted">Matches, claim decisions and updates on your reports. They are kept here, so you can come back to them any time.</p>
        </div>
        <c:if test="${unreadNotifications > 0}">
            <form action="${ctx}/notifications/read-all" method="post" class="page-head__actions">
                <ui:csrf/>
                <c:if test="${unreadOnly}"><input type="hidden" name="filter" value="unread"></c:if>
                <button type="submit" class="btn btn--secondary btn--sm"><ui:icon name="check" size="16"/> Mark all as read</button>
            </form>
        </c:if>
    </div>

    <nav class="pills-nav" aria-label="Filter notifications">
        <a href="${ctx}/notifications" class="${unreadOnly ? '' : 'active'}">All</a>
        <a href="${ctx}/notifications?filter=unread" class="${unreadOnly ? 'active' : ''}">Unread (${unreadNotifications})</a>
    </nav>

    <c:choose>
        <c:when test="${empty notifications}">
            <div class="empty card">
                <ui:icon name="bell" size="32"/>
                <h3>${unreadOnly ? 'You are all caught up' : 'No notifications yet'}</h3>
                <p class="muted">${unreadOnly ? 'There are no unread notifications.'
                        : 'You will be notified here when a report matches yours, when a claim is decided and when your reports change.'}</p>
            </div>
        </c:when>
        <c:otherwise>
            <ul class="notif-list card">
                <c:forEach var="n" items="${notifications}">
                    <li class="notif-row ${n.read ? 'is-read' : 'is-unread'} notif-row--${n.type}">
                        <span class="notif-row__icon"><ui:icon name="${n.type.icon}" size="18"/></span>
                        <div class="notif-row__body">
                            <p class="notif-row__title">
                                <c:if test="${not n.read}"><span class="notif-row__dot" title="Unread"></span></c:if>
                                <c:out value="${n.title}"/>
                            </p>
                            <p class="notif-row__msg"><c:out value="${n.message}"/></p>
                            <p class="notif-row__meta">
                                <span title="${n.createdAtFormatted}"><ui:icon name="clock" size="13"/> ${n.createdAtFormatted}</span>
                                <c:if test="${not empty n.reference}"><span class="badge badge--neutral">${n.reference}</span></c:if>
                                <span class="badge ${n.read ? 'badge--read' : 'badge--unread'}">${n.read ? 'Read' : 'Unread'}</span>
                            </p>
                        </div>
                        <div class="notif-row__actions">
                            <c:if test="${not empty n.link}">
                                <a class="btn btn--secondary btn--xs" href="${ctx}/notifications/open?id=${n.id}">Open</a>
                            </c:if>
                            <c:if test="${not n.read}">
                                <form action="${ctx}/notifications/read" method="post" class="inline-form">
                                    <ui:csrf/><input type="hidden" name="id" value="${n.id}">
                                    <c:if test="${unreadOnly}"><input type="hidden" name="filter" value="unread"></c:if>
                                    <button type="submit" class="btn btn--ghost btn--xs">Mark as read</button>
                                </form>
                            </c:if>
                        </div>
                    </li>
                </c:forEach>
            </ul>
            <p class="muted small notif-list__foot">Showing up to 200 most recent notifications. New notifications appear in the bell automatically (checked every 30 seconds).</p>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
