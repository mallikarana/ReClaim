package com.reclaim.filter;

import com.reclaim.dao.NotificationDAO;
import com.reclaim.dao.UserDAO;
import com.reclaim.model.User;
import com.reclaim.util.WebUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Session-based access control. Every request passes through this filter;
 * only the public pages below are reachable without logging in. Guests who
 * open a protected page are sent to the login page and brought back to that
 * page after a successful login.
 */
public class AuthFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    private static final Set<String> PUBLIC_PATHS = Set.of("/", "/login", "/register", "/favicon.ico");
    private static final String PUBLIC_PREFIX = "/assets/";

    private static final Logger LOG = Logger.getLogger(AuthFilter.class.getName());
    /** The bell's AJAX endpoint: answers 401 instead of redirecting to the login page. */
    private static final String POLL_PATH = "/notifications/poll";

    private final UserDAO userDAO = new UserDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        String path = WebUtil.appPath(request);

        boolean isPublic = PUBLIC_PATHS.contains(path) || path.startsWith(PUBLIC_PREFIX);
        User user = WebUtil.currentUser(request);
        if (user != null && !isPublic) {
            // Re-read the account on every request, so a deactivation or a role
            // change takes effect immediately, not only at the next login.
            User access = userDAO.findAccessById(user.getId());
            if (access == null || !access.isActive()) {
                request.getSession().invalidate();
                WebUtil.flash(request, "error", "Your account has been deactivated. Please contact the Lost & Found / Administration office.");
                WebUtil.redirect(request, response, "/login");
                return;
            }
            user.setRole(access.getRole());
            // The admin module: the role check happens here, on the server, for every /admin request.
            if ((path.equals("/admin") || path.startsWith("/admin/")) && !user.isAdmin()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }
        if (isPublic || user != null) {
            // Logged-in pages must not be served from the browser cache after logout.
            if (!isPublic) {
                response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                response.setHeader("Pragma", "no-cache");
                response.setDateHeader("Expires", 0);
                exposeUnreadCount(request, user, path);
            }
            chain.doFilter(request, response);
            return;
        }

        // The notification poll is made by JavaScript: a redirect to an HTML page would be useless.
        if (POLL_PATH.equals(path)) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        // Remember where the guest wanted to go (GET only), then ask them to log in.
        if ("GET".equals(request.getMethod())) {
            String target = path + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            request.getSession().setAttribute(WebUtil.SESSION_REDIRECT_AFTER_LOGIN, target);
        }
        WebUtil.flash(request, "info", "Please log in to continue.");
        WebUtil.redirect(request, response, "/login");
    }

    /**
     * Puts the unread notification count on the request, so the bell badge is
     * right on the first paint (JavaScript then keeps it up to date).
     * Best-effort: a database problem here never blocks the page.
     */
    private void exposeUnreadCount(HttpServletRequest request, User user, String path) {
        if (!"GET".equals(request.getMethod()) || path.startsWith("/uploads/") || path.startsWith("/notifications/")) {
            return;
        }
        try {
            request.setAttribute("unreadNotifications", notificationDAO.countUnread(user.getId()));
        } catch (RuntimeException e) {
            LOG.log(Level.FINE, "Unread notification count not available", e);
        }
    }
}
