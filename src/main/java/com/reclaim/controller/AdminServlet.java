package com.reclaim.controller;

import com.reclaim.exception.ValidationException;
import com.reclaim.model.CampusLocation;
import com.reclaim.model.Claim;
import com.reclaim.model.ClaimStatus;
import com.reclaim.model.Item;
import com.reclaim.model.ItemFilter;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;
import com.reclaim.model.User;
import com.reclaim.service.AdminService;
import com.reclaim.service.ClaimService;
import com.reclaim.service.ItemService;
import com.reclaim.service.UserService;
import com.reclaim.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Admin module (administrators only).
 *
 *   GET  /admin                 dashboard
 *   GET  /admin/custody         found items awaiting official handover
 *   GET  /admin/item?id=N       one report with its private details and claims
 *   POST /admin/item/custody    confirm receipt / reject the finder's declaration
 *   POST /admin/item/status     close or re-open a report (moderation)
 *   GET  /admin/reports         every report, with filters
 *   GET  /admin/claims          claims, pending first
 *   GET  /admin/claim?id=N      one claim with private details and evidence
 *   POST /admin/claim/decide    approve / reject after checking evidence
 *   GET  /admin/users           accounts; POST /admin/users activates or deactivates
 *   GET  /admin/audit           audit log
 *
 * AuthFilter already blocks non-administrators from /admin; every method
 * here checks again, so a mistake in one place cannot open the module.
 */
@WebServlet({"/admin", "/admin/custody", "/admin/item", "/admin/item/custody", "/admin/item/status",
        "/admin/reports", "/admin/claims", "/admin/claim", "/admin/claim/decide", "/admin/users", "/admin/audit"})
public class AdminServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final AdminService adminService = new AdminService();
    private final ItemService itemService = new ItemService();
    private final ClaimService claimService = new ClaimService();
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (requireAdmin(request, response) == null) return;
        request.setAttribute("activeNav", "admin");
        switch (request.getServletPath()) {
            case "/admin" -> {
                request.setAttribute("counts", adminService.dashboardCounts());
                request.setAttribute("custodyQueue", adminService.awaitingCustody());
                request.setAttribute("pendingClaims", adminService.claims(ClaimStatus.PENDING));
                request.setAttribute("audit", adminService.recentAudit(8));
                render(request, response, "dashboard");
            }
            case "/admin/custody" -> {
                request.setAttribute("items", adminService.awaitingCustody());
                render(request, response, "custody");
            }
            case "/admin/item" -> showItem(request, response);
            case "/admin/reports" -> {
                ItemFilter filter = new ItemFilter();
                filter.setType(ItemType.fromString(request.getParameter("type")));
                filter.setLocation(CampusLocation.fromString(request.getParameter("location")));
                filter.setKeyword(request.getParameter("q"));
                String status = request.getParameter("status");
                filter.setStatus("ALL".equals(status) || status == null ? null : ItemStatus.fromString(status));
                request.setAttribute("filter", filter);
                request.setAttribute("statusParam", status == null ? "ALL" : status);
                request.setAttribute("items", itemService.browse(filter));
                request.setAttribute("pendingCounts", adminService.pendingClaimCounts());
                render(request, response, "reports");
            }
            case "/admin/claims" -> {
                ClaimStatus status = ClaimStatus.fromString(request.getParameter("status"));
                request.setAttribute("statusParam", status == null ? "ALL" : status.name());
                request.setAttribute("claims", adminService.claims(status));
                render(request, response, "claims");
            }
            case "/admin/claim" -> showClaim(request, response);
            case "/admin/users" -> {
                request.setAttribute("users", userService.findAll());
                render(request, response, "users");
            }
            case "/admin/audit" -> {
                request.setAttribute("audit", adminService.recentAudit(200));
                render(request, response, "audit");
            }
            default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) return;
        String back;
        try {
            switch (request.getServletPath()) {
                case "/admin/item/custody" -> {
                    int itemId = WebUtil.intParam(request, "id");
                    back = "/admin/item?id=" + itemId;
                    if ("confirm".equals(request.getParameter("action"))) {
                        adminService.confirmCustody(admin.getId(), itemId, request.getParameter("note"));
                        WebUtil.flash(request, "success", "Recorded: the office has officially received report #" + itemId + ".");
                    } else {
                        adminService.rejectDeclaration(admin.getId(), itemId, request.getParameter("note"));
                        WebUtil.flash(request, "success", "The finder's handover declaration was marked as not confirmed.");
                    }
                }
                case "/admin/item/status" -> {
                    int itemId = WebUtil.intParam(request, "id");
                    back = "/admin/item?id=" + itemId;
                    adminService.moderateReport(admin.getId(), itemId, request.getParameter("status"), request.getParameter("reason"));
                    WebUtil.flash(request, "success", "Report #" + itemId + " was updated.");
                }
                case "/admin/claim/decide" -> {
                    int claimId = WebUtil.intParam(request, "id");
                    back = "/admin/claim?id=" + claimId;
                    adminService.decideClaim(admin.getId(), claimId, request.getParameter("decision"),
                            request.getParameter("note"), request.getParameter("evidence"));
                    WebUtil.flash(request, "success", "Decision recorded for claim #" + claimId + ".");
                }
                case "/admin/users" -> {
                    back = "/admin/users";
                    boolean activate = "activate".equals(request.getParameter("action"));
                    adminService.setUserActive(admin.getId(), WebUtil.intParam(request, "id"), activate, request.getParameter("reason"));
                    WebUtil.flash(request, "success", activate ? "The account was activated." : "The account was deactivated.");
                }
                default -> {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
            }
        } catch (ValidationException e) {
            WebUtil.flash(request, "error", String.join(" ", e.getFieldErrors().values()));
            String referer = request.getServletPath();
            back = switch (referer) {
                case "/admin/claim/decide" -> "/admin/claim?id=" + WebUtil.intParam(request, "id");
                case "/admin/users" -> "/admin/users";
                default -> "/admin/item?id=" + WebUtil.intParam(request, "id");
            };
        }
        WebUtil.redirect(request, response, back);
    }

    private void showItem(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Item item = itemService.findById(WebUtil.intParam(request, "id"));
        if (item == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("item", item);
        request.setAttribute("reporter", userService.findById(item.getUserId()));
        if (item.isLost()) {
            request.setAttribute("privateDetails", adminService.privateDetailsOf(item.getId()));
        } else {
            request.setAttribute("claims", claimService.claimsOnItem(item.getId()));
        }
        render(request, response, "item");
    }

    private void showClaim(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Claim claim = adminService.claimWithPrivateDetails(WebUtil.intParam(request, "id"));
        if (claim == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("claim", claim);
        request.setAttribute("item", itemService.findById(claim.getItemId()));
        request.setAttribute("claimant", userService.findById(claim.getClaimantId()));
        if (claim.getLostItemId() != null) {
            request.setAttribute("lostItem", itemService.findById(claim.getLostItemId()));
            request.setAttribute("lostPrivateDetails", adminService.privateDetailsOf(claim.getLostItemId()));
        }
        render(request, response, "claim");
    }

    /** Returns the administrator, or sends 403 Forbidden and returns null. */
    private static User requireAdmin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = WebUtil.currentUser(request);
        if (user == null || !user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return null;
        }
        return user;
    }

    private static void render(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        WebUtil.render(request, response, "admin/" + view);
    }
}
