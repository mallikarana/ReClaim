package com.reclaim.controller;

import com.reclaim.exception.ValidationException;
import com.reclaim.model.CampusLocation;
import com.reclaim.model.Item;
import com.reclaim.model.ItemType;
import com.reclaim.model.ReportForm;
import com.reclaim.model.User;
import com.reclaim.service.ItemService;
import com.reclaim.service.NotificationService;
import com.reclaim.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.time.LocalDate;

/**
 * Module 2 - report a LOST or FOUND item, and let a finder complete or
 * correct their own Found report.
 *   GET  /report?type=lost|found     shows the empty form; POST saves it
 *   GET  /report/edit?id=N           shows the finder's Found report; POST updates it
 *
 * {@code @MultipartConfig} enables file uploads (the optional photo). The
 * container limit (10 MB) is a safety net; the real 5 MB rule is checked in
 * ImageStorageService so the user gets a friendly message.
 */
@WebServlet({"/report", "/report/edit"})
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 10 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
public class ReportItemServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ItemService itemService = new ItemService();
    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isEdit(request)) {
            Item item = itemService.findById(WebUtil.intParam(request, "id"));
            if (!itemService.canEdit(item, WebUtil.currentUser(request).getId())) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            showForm(request, response, ItemType.FOUND, ReportForm.fromItem(item), item);
            return;
        }
        ItemType type = ItemType.fromString(request.getParameter("type"));
        showForm(request, response, type == null ? ItemType.LOST : type, new ReportForm(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = WebUtil.currentUser(request);
        ReportForm form = readForm(request);
        boolean edit = isEdit(request);
        int itemId = WebUtil.intParam(request, "id");
        try {
            Part image = request.getPart("image");
            Item item;
            if (edit) {
                form.setType(ItemType.FOUND.name());
                item = itemService.updateFoundReport(user.getId(), itemId, form, image);
                WebUtil.flash(request, "success", item.isComplete()
                        ? "Your found item report is updated."
                        : "Your changes are saved. The report is still marked incomplete until all details are added.");
            } else {
                item = itemService.createReport(user.getId(), form, image);
                String message;
                if (item.isFound() && !item.isComplete()) {
                    message = "Your incomplete found report is published. Complete it from My Reports when you can.";
                } else {
                    message = "Your " + item.getType().getLabel().toLowerCase()
                            + " item report was submitted. We've checked it for potential matches below.";
                }
                WebUtil.flash(request, "success", message);
            }
            // Look for new potential matches in the background and notify both reporters.
            notificationService.checkMatchesInBackground(item.getId());
            WebUtil.redirect(request, response, "/item?id=" + item.getId());
        } catch (ValidationException e) {
            request.setAttribute("errors", e.getFieldErrors());
            if (edit) {
                Item item = itemService.findById(itemId);
                if (!itemService.canEdit(item, user.getId())) {
                    WebUtil.flash(request, "error", e.getFieldErrors().values().iterator().next());
                    WebUtil.redirect(request, response, "/my-reports");
                    return;
                }
                showForm(request, response, ItemType.FOUND, form, item);
            } else {
                ItemType type = ItemType.fromString(form.getType());
                showForm(request, response, type == null ? ItemType.LOST : type, form, null);
            }
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, ItemType type,
                          ReportForm form, Item editing) throws ServletException, IOException {
        request.setAttribute("type", type);
        request.setAttribute("form", form);
        request.setAttribute("editing", editing);
        request.setAttribute("today", LocalDate.now().toString());
        request.setAttribute("minDate", LocalDate.now().minusDays(ItemService.MAX_AGE_DAYS).toString());
        request.setAttribute("locationGroups", CampusLocation.grouped());
        CampusLocation chosen = CampusLocation.fromString(form.getLocation());
        request.setAttribute("locationDetailHint", chosen != null && chosen.isNeedsDetail() ? chosen.getDetailHint() : null);
        WebUtil.render(request, response, "items/report");
    }

    private static boolean isEdit(HttpServletRequest request) {
        return "/report/edit".equals(request.getServletPath());
    }

    private static ReportForm readForm(HttpServletRequest request) {
        ReportForm f = new ReportForm();
        f.setType(request.getParameter("type"));
        f.setTitle(request.getParameter("title"));
        f.setCategory(request.getParameter("category"));
        f.setDescription(request.getParameter("description"));
        f.setColour(request.getParameter("colour"));
        f.setLocation(request.getParameter("location"));
        f.setLocationSpecified(request.getParameter("locationSpecified"));
        f.setLocationDetails(request.getParameter("locationDetails"));
        f.setIncidentDate(request.getParameter("incidentDate"));
        f.setStartTime(request.getParameter("startTime"));
        f.setEndTime(request.getParameter("endTime"));
        f.setTimeUnknown(request.getParameter("timeUnknown") != null);
        f.setFinderHandover(request.getParameter("finderHandover"));
        f.setHandoverRecipient(request.getParameter("handoverRecipient"));
        f.setHandoverDate(request.getParameter("handoverDate"));
        f.setHandoverTime(request.getParameter("handoverTime"));
        f.setDeclaration(request.getParameter("declaration") != null);
        f.setPrivateDetails(request.getParameter("privateDetails"));
        f.setPartial("partial".equals(request.getParameter("submitMode")));
        return f;
    }
}
