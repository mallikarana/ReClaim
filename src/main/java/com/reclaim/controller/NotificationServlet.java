package com.reclaim.controller;

import com.reclaim.model.Notification;
import com.reclaim.model.User;
import com.reclaim.service.NotificationService;
import com.reclaim.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * In-app notifications of the logged-in user.
 *
 *   GET  /notifications            notification history (?filter=unread for unread only)
 *   GET  /notifications/poll       JSON for the bell: unread count + latest notifications
 *                                  (called by app.js every 30 seconds, AJAX polling)
 *   GET  /notifications/open?id=N  marks N as read and goes to its report / claim
 *   POST /notifications/read       marks one as read      (CSRF-protected)
 *   POST /notifications/read-all   marks all as read      (CSRF-protected)
 *
 * The user id always comes from the session, never from the request, and
 * every DAO query filters on it: nobody can read or change another user's
 * notifications. AuthFilter already guarantees a logged-in user here.
 */
@WebServlet({"/notifications", "/notifications/poll", "/notifications/open",
        "/notifications/read", "/notifications/read-all"})
public class NotificationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = WebUtil.currentUser(request);
        switch (request.getServletPath()) {
            case "/notifications" -> {
                boolean unreadOnly = "unread".equals(request.getParameter("filter"));
                request.setAttribute("unreadOnly", unreadOnly);
                request.setAttribute("notifications",
                        notificationService.recent(user.getId(), unreadOnly, NotificationService.PAGE_SIZE));
                request.setAttribute("unreadNotifications", notificationService.unreadCount(user.getId()));
                request.setAttribute("activeNav", "notifications");
                WebUtil.render(request, response, "notifications");
            }
            case "/notifications/poll" -> writePoll(request, response, user.getId());
            case "/notifications/open" -> {
                Notification n = notificationService.findForUser(WebUtil.intParam(request, "id"), user.getId());
                if (n == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                notificationService.markRead(n.getId(), user.getId());
                String link = n.getLink();
                WebUtil.redirect(request, response, NotificationService.isSafeLink(link) ? link : "/notifications");
            }
            default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = WebUtil.currentUser(request);
        switch (request.getServletPath()) {
            case "/notifications/read" -> notificationService.markRead(WebUtil.intParam(request, "id"), user.getId());
            case "/notifications/read-all" -> {
                int changed = notificationService.markAllRead(user.getId());
                if (!isAjax(request)) {
                    WebUtil.flash(request, "success", changed == 0 ? "You have no unread notifications."
                            : "Marked " + changed + (changed == 1 ? " notification" : " notifications") + " as read.");
                }
            }
            default -> {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }
        if (isAjax(request)) {
            writePoll(request, response, user.getId());
        } else {
            String back = "unread".equals(request.getParameter("filter")) ? "/notifications?filter=unread" : "/notifications";
            WebUtil.redirect(request, response, back);
        }
    }

    /** {"unread":2,"latestId":17,"items":[{...}, ...]} - newest first. */
    private void writePoll(HttpServletRequest request, HttpServletResponse response, int userId) throws IOException {
        int unread = notificationService.unreadCount(userId);
        List<Notification> latest = notificationService.recent(userId, false, NotificationService.DROPDOWN_SIZE);
        String ctx = request.getContextPath();

        StringBuilder json = new StringBuilder(256);
        json.append("{\"unread\":").append(unread)
            .append(",\"latestId\":").append(latest.isEmpty() ? 0 : latest.get(0).getId())
            .append(",\"items\":[");
        for (int i = 0; i < latest.size(); i++) {
            Notification n = latest.get(i);
            if (i > 0) json.append(',');
            json.append("{\"id\":").append(n.getId())
                .append(",\"type\":").append(quote(n.getType().name()))
                .append(",\"icon\":").append(quote(n.getType().getIcon()))
                .append(",\"title\":").append(quote(n.getTitle()))
                .append(",\"message\":").append(quote(n.getMessage()))
                .append(",\"reference\":").append(quote(n.getReference()))
                .append(",\"time\":").append(quote(n.getTimeAgo()))
                .append(",\"date\":").append(quote(n.getCreatedAtFormatted()))
                .append(",\"read\":").append(n.isRead())
                .append(",\"url\":").append(quote(ctx + "/notifications/open?id=" + n.getId()))
                .append('}');
        }
        json.append("]}");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        try (PrintWriter out = response.getWriter()) {
            out.write(json.toString());
        }
    }

    private static boolean isAjax(HttpServletRequest request) {
        return "fetch".equals(request.getHeader("X-Requested-With"));
    }

    /** JSON string literal. Escapes quotes, backslashes, control characters and "<" (safe inside HTML too). */
    static String quote(String value) {
        if (value == null) return "null";
        StringBuilder sb = new StringBuilder(value.length() + 2).append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }
}
