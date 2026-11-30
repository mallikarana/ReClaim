package com.reclaim.controller;

import com.reclaim.exception.ValidationException;
import com.reclaim.model.User;
import com.reclaim.service.ClaimService;
import com.reclaim.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Claims from the claimant's side.
 *   GET  /claims            my claims and their status
 *   POST /claims            submit a claim on a found item
 *   POST /claims/withdraw   withdraw one of my pending claims
 */
@WebServlet({"/claims", "/claims/withdraw"})
public class ClaimServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /**
     * Session attribute holding a claim form that failed validation, so the
     * item page can show it again with the errors. It belongs to this user's
     * session only and is removed as soon as the item page has read it.
     */
    public static final String SESSION_CLAIM_DRAFT = "claimDraft";

    private final ClaimService claimService = new ClaimService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/claims".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("claims", claimService.myClaims(WebUtil.currentUser(request).getId()));
        WebUtil.render(request, response, "claims");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User user = WebUtil.currentUser(request);
        if ("/claims/withdraw".equals(request.getServletPath())) {
            try {
                claimService.withdraw(WebUtil.intParam(request, "id"), user.getId());
                WebUtil.flash(request, "success", "Your claim was withdrawn.");
            } catch (ValidationException e) {
                WebUtil.flash(request, "error", e.getFieldErrors().values().iterator().next());
            }
            WebUtil.redirect(request, response, "/claims");
            return;
        }
        int itemId = WebUtil.intParam(request, "itemId");
        try {
            claimService.submit(user.getId(), itemId, request.getParameter("explanation"),
                    request.getParameter("privateDetails"), WebUtil.intParam(request, "lostItemId"));
            WebUtil.flash(request, "success", "Your claim was submitted. Visit the Lost & Found / Administration "
                    + "office with proof of ownership; an administrator will verify it and decide.");
        } catch (ValidationException e) {
            Map<String, String> errors = e.getFieldErrors();
            if (errors.containsKey("claim")) {
                // The item cannot be claimed at all: nothing to keep.
                WebUtil.flash(request, "error", errors.get("claim"));
            } else {
                Map<String, Object> draft = new HashMap<>();
                draft.put("itemId", itemId);
                draft.put("explanation", keep(request.getParameter("explanation")));
                draft.put("privateDetails", keep(request.getParameter("privateDetails")));
                draft.put("lostItemId", WebUtil.intParam(request, "lostItemId"));
                draft.put("errors", errors);
                request.getSession().setAttribute(SESSION_CLAIM_DRAFT, draft);
                WebUtil.flash(request, "error", "Your claim was not submitted. Please correct the highlighted fields.");
            }
        }
        WebUtil.redirect(request, response, "/item?id=" + itemId + "#claim");
    }

    /** What the user typed, limited to the form's maximum length. */
    private static String keep(String value) {
        if (value == null) return "";
        return value.length() > 1000 ? value.substring(0, 1000) : value;
    }
}
