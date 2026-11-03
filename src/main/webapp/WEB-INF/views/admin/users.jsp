<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="pageTitle" value="User accounts"/>
<c:set var="adminTab" value="users"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container">
    <div class="page-head"><div><p class="eyebrow">Admin module</p><h1>User accounts</h1>
        <p class="muted">A deactivated account is logged out at once and cannot log in. Its reports stay visible.</p></div></div>
    <%@ include file="/WEB-INF/views/admin/nav.jspf" %>

    <div class="card table-wrap"><table class="table">
        <thead><tr><th>Name</th><th>Email</th><th>Type</th><th>Role</th><th>Joined</th><th>Last login</th><th>Account</th></tr></thead>
        <tbody>
        <c:forEach var="u" items="${users}">
            <tr class="${u.active ? '' : 'row--inactive'}">
                <td><c:out value="${u.fullName}"/><c:if test="${not empty u.universityId}"><br><span class="small muted"><c:out value="${u.universityId}"/></span></c:if></td>
                <td><c:out value="${u.email}"/></td>
                <td>${u.userType.label}</td>
                <td>${u.admin ? '<span class="badge badge--neutral">Admin</span>' : 'User'}</td>
                <td class="nowrap small">${u.createdAtFormatted}</td>
                <td class="nowrap small">${empty u.lastLoginAt ? '-' : u.lastLoginAtFormatted}</td>
                <td>
                    <c:choose>
                        <c:when test="${u.admin or u.id == authUser.id}"><span class="muted small">${u.active ? 'Active' : 'Deactivated'}</span></c:when>
                        <c:when test="${u.active}">
                            <form action="${ctx}/admin/users" method="post" class="inline-form inline-form--reason">
                                <ui:csrf/><input type="hidden" name="id" value="${u.id}"><input type="hidden" name="action" value="deactivate">
                                <input type="text" name="reason" required minlength="5" maxlength="255" placeholder="Reason" aria-label="Reason for deactivating">
                                <button type="submit" class="btn btn--ghost btn--xs">Deactivate</button>
                            </form>
                        </c:when>
                        <c:otherwise>
                            <form action="${ctx}/admin/users" method="post" class="inline-form">
                                <ui:csrf/><input type="hidden" name="id" value="${u.id}"><input type="hidden" name="action" value="activate">
                                <span class="badge badge--claim-REJECTED">Deactivated</span>
                                <button type="submit" class="btn btn--secondary btn--xs">Activate</button>
                            </form>
                        </c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
        </tbody></table></div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
