package com.reclaim.controller;

import com.reclaim.model.Claim;
import com.reclaim.model.ClaimStatus;
import com.reclaim.model.Item;
import com.reclaim.model.User;
import com.reclaim.service.ClaimService;
import com.reclaim.service.ItemService;
import com.reclaim.service.MatchingService;
import com.reclaim.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Shows one report. The owner additionally sees the potential matches for it
 * and can change its status; other users see the public details and, for a
 * found item, can submit a claim. Private ownership details never reach this
 * page: the beans loaded here do not contain them.
 */
@WebServlet("/item")
public class ItemDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ItemService itemService = new ItemService();
    private final MatchingService matchingService = new MatchingService();
    private final ClaimService claimService = new ClaimService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id = WebUtil.intParam(request, "id");
        Item item = id > 0 ? itemService.findById(id) : null;
        if (item == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        User user = WebUtil.currentUser(request);
        boolean owner = item.getUserId() == user.getId();
        request.setAttribute("item", item);
        request.setAttribute("owner", owner);
        request.setAttribute("canEdit", itemService.canEdit(item, user.getId()));
        if (owner) {
            request.setAttribute("matches", matchingService.findMatchesFor(item));
        }
        if (item.isFound()) {
            List<Claim> claims = claimService.claimsOnItem(item.getId());
            if (owner) {
                // The finder sees only how many claims exist, never who or what they said.
                long pending = claims.stream().filter(Claim::isPending).count();
                request.setAttribute("pendingClaimCount", pending);
            } else {
                Claim mine = null;
                for (Claim c : claims) {
                    if (c.getClaimantId() == user.getId() && (mine == null || c.isPending())) mine = c;
                }
                request.setAttribute("myClaim", mine);
                boolean canClaim = item.isOpen() && (mine == null || mine.getStatus() != ClaimStatus.PENDING);
                request.setAttribute("canClaim", canClaim);
                if (canClaim) {
                    List<Item> myLost = new ArrayList<>();
                    for (Item it : itemService.findByUser(user.getId())) {
                        if (it.isLost() && it.isOpen()) myLost.add(it);
                    }
                    request.setAttribute("myLostReports", myLost);
                    moveClaimDraft(request, item.getId());
                }
            }
        }
        WebUtil.render(request, response, "items/detail");
    }

    /** Shows a claim form that failed validation once, then forgets it. */
    private static void moveClaimDraft(HttpServletRequest request, int itemId) {
        HttpSession session = request.getSession(false);
        Object draft = session == null ? null : session.getAttribute(ClaimServlet.SESSION_CLAIM_DRAFT);
        if (draft instanceof Map<?, ?> map && Integer.valueOf(itemId).equals(map.get("itemId"))) {
            session.removeAttribute(ClaimServlet.SESSION_CLAIM_DRAFT);
            request.setAttribute("claimDraft", map);
        }
    }
}
