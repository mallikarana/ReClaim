<%@ include file="/WEB-INF/views/common/taglibs.jspf" %>
<c:set var="isLost" value="${type == 'LOST'}"/>
<c:set var="isEdit" value="${not empty editing}"/>
<c:set var="pageTitle" value="${isEdit ? 'Complete your found report' : (isLost ? 'Report a lost item' : 'Report a found item')}"/>
<c:set var="activeNav" value="${isEdit ? 'my-reports' : (isLost ? 'report-lost' : 'report-found')}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<div class="container container--narrow">
    <div class="page-head">
        <div>
            <p class="eyebrow">${isEdit ? 'Report #' += editing.id : 'New report'}</p>
            <h1 data-type-title data-lost="Report a lost item" data-found="Report a found item">${pageTitle}</h1>
            <c:choose>
                <c:when test="${isEdit}">
                    <p class="muted">Add the missing details or update your handover declaration. Only you can edit this report,
                        until the Lost &amp; Found office confirms it has received the item.</p>
                </c:when>
                <c:otherwise>
                    <p class="muted" data-type-hint
                       data-lost="Tell us what you lost. The more detail you give, the better the matching works."
                       data-found="Thank you for helping! Describe what you found and hand it in to the Lost & Found / Administration office.">
                        ${isLost ? 'Tell us what you lost. The more detail you give, the better the matching works.'
                                 : 'Thank you for helping! Describe what you found and hand it in to the Lost &amp; Found / Administration office.'}
                    </p>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${not empty errors}">
        <div class="alert alert--error" role="alert"><ui:icon name="alert"/><span>Please correct the highlighted fields below.</span></div>
        <c:if test="${not empty errors.edit}"><div class="alert alert--error" role="alert"><ui:icon name="alert"/><span><c:out value="${errors.edit}"/></span></div></c:if>
    </c:if>

    <form action="${ctx}${isEdit ? '/report/edit' : '/report'}" method="post" enctype="multipart/form-data"
          class="form report-form ${isLost ? 'theme-lost' : 'theme-found'}" novalidate data-validate data-report-form>
        <ui:csrf/>
        <c:if test="${isEdit}"><input type="hidden" name="id" value="${editing.id}"></c:if>

        <c:choose>
            <c:when test="${isEdit}">
                <input type="hidden" name="type" value="FOUND" data-fixed-type>
            </c:when>
            <c:otherwise>
                <section class="card form-section">
                    <div class="type-switch" role="radiogroup" aria-label="Report type">
                        <label class="type-switch__option type-switch__option--lost">
                            <input type="radio" name="type" value="LOST" ${isLost ? 'checked' : ''}>
                            <span><ui:icon name="help" size="20"/> <b>I lost something</b><small>Looking for my item</small></span>
                        </label>
                        <label class="type-switch__option type-switch__option--found">
                            <input type="radio" name="type" value="FOUND" ${isLost ? '' : 'checked'}>
                            <span><ui:icon name="package" size="20"/> <b>I found something</b><small>Want to return it</small></span>
                        </label>
                    </div>
                </section>
            </c:otherwise>
        </c:choose>

        <section class="card form-section">
            <h2 class="form-section__title"><span class="form-section__num">1</span> What is it?</h2>
            <div class="form-grid">
                <div class="field field--full ${not empty errors.title ? 'has-error' : ''}">
                    <label for="title">Item name <span class="req">*</span></label>
                    <input type="text" id="title" name="title" value="${fn:escapeXml(form.title)}" required minlength="3" maxlength="100"
                           placeholder="e.g. Black Samsung Galaxy phone">
                    <c:if test="${not empty errors.title}"><p class="field__error"><c:out value="${errors.title}"/></p></c:if>
                </div>
                <div class="field field--full ${not empty errors.category ? 'has-error' : ''}">
                    <label for="category">Category <span class="req">*</span></label>
                    <select id="category" name="category" required>
                        <option value="">Select a category</option>
                        <c:forEach var="cat" items="${applicationScope.categories}">
                            <option value="${cat.name}" ${form.category == cat.name ? 'selected' : ''}>${cat.label}</option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors.category}"><p class="field__error"><c:out value="${errors.category}"/></p></c:if>
                </div>
                <div class="field field--full ${not empty errors.colour ? 'has-error' : ''}">
                    <span class="label">Main colour <span class="req">*</span></span>
                    <div class="swatches" role="radiogroup" aria-label="Main colour">
                        <c:forEach var="col" items="${applicationScope.colours}">
                            <label class="swatch-option" title="${col.label}">
                                <input type="radio" name="colour" value="${col.name}" ${form.colour == col.name ? 'checked' : ''} required>
                                <span class="swatch-option__chip"><span class="swatch" style="background:${col.swatch}"></span>${col.label}</span>
                            </label>
                        </c:forEach>
                    </div>
                    <c:if test="${not empty errors.colour}"><p class="field__error"><c:out value="${errors.colour}"/></p></c:if>
                </div>
            </div>
        </section>

        <section class="card form-section">
            <h2 class="form-section__title"><span class="form-section__num">2</span> Where and when?</h2>
            <div class="form-grid">
                <div class="field field--full ${not empty errors.location ? 'has-error' : ''}">
                    <label for="location">Campus location <span class="req">*</span></label>
                    <select id="location" name="location" required data-location-select>
                        <option value="">Select a location</option>
                        <ui:locationOptions selected="${form.location}"/>
                    </select>
                    <c:if test="${not empty errors.location}"><p class="field__error"><c:out value="${errors.location}"/></p></c:if>
                </div>
                <div class="field field--full ${not empty errors.locationSpecified ? 'has-error' : ''}" data-location-detail ${empty locationDetailHint ? 'hidden' : ''}>
                    <label for="locationSpecified"><span data-location-detail-label><c:out value="${empty locationDetailHint ? 'Specify the place' : locationDetailHint}"/></span> <span class="req">*</span></label>
                    <input type="text" id="locationSpecified" name="locationSpecified" value="${fn:escapeXml(form.locationSpecified)}"
                           minlength="2" maxlength="100" placeholder="e.g. name of the hostel" ${empty locationDetailHint ? 'disabled' : 'required'}>
                    <c:if test="${not empty errors.locationSpecified}"><p class="field__error"><c:out value="${errors.locationSpecified}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.incidentDate ? 'has-error' : ''}">
                    <label for="incidentDate"><span data-type-text data-lost="Date lost" data-found="Date found">${isLost ? 'Date lost' : 'Date found'}</span> <span class="req">*</span></label>
                    <input type="date" id="incidentDate" name="incidentDate" required min="${minDate}" max="${today}"
                           value="${empty form.incidentDate ? today : fn:escapeXml(form.incidentDate)}">
                    <c:if test="${not empty errors.incidentDate}"><p class="field__error"><c:out value="${errors.incidentDate}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.incidentTime ? 'has-error' : ''}" data-time-range>
                    <span class="label">Approximate time <span class="optional">(optional)</span></span>
                    <div class="time-range">
                        <input type="time" name="startTime" aria-label="From" value="${fn:escapeXml(form.startTime)}" data-time-start>
                        <span class="muted">to</span>
                        <input type="time" name="endTime" aria-label="To" value="${fn:escapeXml(form.endTime)}" data-time-end>
                    </div>
                    <label class="checkbox checkbox--inline">
                        <input type="checkbox" name="timeUnknown" value="1" ${form.timeUnknown ? 'checked' : ''} data-time-unknown>
                        I'm not sure of the approximate time
                    </label>
                    <c:if test="${not empty errors.incidentTime}"><p class="field__error"><c:out value="${errors.incidentTime}"/></p></c:if>
                </div>
                <div class="field field--full ${not empty errors.locationDetails ? 'has-error' : ''}">
                    <label for="locationDetails">Location details <span class="optional">(optional)</span></label>
                    <input type="text" id="locationDetails" name="locationDetails" value="${fn:escapeXml(form.locationDetails)}" maxlength="150"
                           placeholder="e.g. 2nd floor reading room, near the window">
                    <c:if test="${not empty errors.locationDetails}"><p class="field__error"><c:out value="${errors.locationDetails}"/></p></c:if>
                </div>
            </div>
        </section>

        <section class="card form-section">
            <h2 class="form-section__title"><span class="form-section__num">3</span> Describe it</h2>
            <div class="field ${not empty errors.description ? 'has-error' : ''}">
                <label for="description">Description (minimum 10 characters) <span class="req" data-description-required>*</span></label>
                <textarea id="description" name="description" rows="5" required maxlength="1000" data-counter data-min-trimmed="10"
                          placeholder="Brand, model, stickers, scratches, contents... anything that helps identify it."><c:out value="${form.description}"/></textarea>
                <div class="field__row">
                    <c:choose>
                        <c:when test="${not empty errors.description}"><p class="field__error"><c:out value="${errors.description}"/></p></c:when>
                        <c:otherwise><p class="field__hint" data-type-text data-lost="Shown to everyone. Put details only you would know in the private box below." data-found="Shown to everyone. Keep one identifying detail back: the office uses it to check the real owner.">${isLost ? 'Shown to everyone. Put details only you would know in the private box below.' : 'Shown to everyone. Keep one identifying detail back: the office uses it to check the real owner.'}</p></c:otherwise>
                    </c:choose>
                    <span class="counter" data-counter-for="description">0 / 1000</span>
                </div>
            </div>

            <div class="field ${not empty errors.image ? 'has-error' : ''}">
                <span class="label">Photo <span class="optional">(optional, max 5 MB)</span></span>
                <c:if test="${isEdit and editing.hasImage}"><p class="field__hint">The current photo is kept unless you choose a new one.</p></c:if>
                <label class="dropzone" data-dropzone>
                    <input type="file" name="image" accept="image/jpeg,image/png,image/gif,image/webp" data-image-input data-max-bytes="5242880">
                    <span class="dropzone__empty">
                        <ui:icon name="upload" size="28"/>
                        <b>Click to choose a photo</b>
                        <small>JPG, PNG, GIF or WEBP</small>
                    </span>
                    <img class="dropzone__preview" alt="Selected photo preview" hidden>
                </label>
                <c:if test="${not empty errors.image}"><p class="field__error"><c:out value="${errors.image}"/></p></c:if>
                <c:if test="${not empty errors and empty errors.image}"><p class="field__hint">If you had chosen a photo, please select it again.</p></c:if>
                <p class="field__error" data-image-error hidden></p>
            </div>
        </section>

        <%-- LOST only: Level 2 private identifying information --%>
        <section class="card form-section" data-show-for="LOST" ${isLost ? '' : 'hidden'}>
            <h2 class="form-section__title"><span class="form-section__num">4</span> Private identifying details</h2>
            <div class="notice notice--private">
                <ui:icon name="lock" size="18"/>
                <div><b>Only administrators can see this.</b>
                    <p class="small">It is never shown on public pages or used for matching. The office uses it to check
                        that a claimant is the real owner.</p></div>
            </div>
            <div class="field ${not empty errors.privateDetails ? 'has-error' : ''}">
                <label for="privateDetails">Details only the owner would know <span class="optional">(optional, recommended)</span></label>
                <textarea id="privateDetails" name="privateDetails" rows="3" maxlength="1000" ${isLost ? '' : 'disabled'}
                          placeholder="e.g. a scratch on the back near the camera, the lock-screen photo, the last 4 digits of the serial number"><c:out value="${form.privateDetails}"/></textarea>
                <c:if test="${not empty errors.privateDetails}"><p class="field__error"><c:out value="${errors.privateDetails}"/></p></c:if>
            </div>
        </section>

        <%-- FOUND only: handover to the Lost & Found office --%>
        <section class="card form-section" data-show-for="FOUND" ${isLost ? 'hidden' : ''}>
            <h2 class="form-section__title"><span class="form-section__num">4</span> Handover to the Lost &amp; Found office</h2>
            <div class="notice notice--handover">
                <ui:icon name="info" size="18"/>
                <div><b>Please hand the item in to the Lost &amp; Found / Administration office.</b>
                    <p class="small">You don't need to keep it or find the owner yourself. The office confirms receipt and returns
                        the item to its owner after checking proof of ownership.</p></div>
            </div>
            <div class="field ${not empty errors.finderHandover ? 'has-error' : ''}">
                <span class="label">Have you handed the item over? <span class="req">*</span></span>
                <div class="choice-row" role="radiogroup" aria-label="Handover">
                    <label class="choice"><input type="radio" name="finderHandover" value="NOT_YET" ${form.finderHandover == 'NOT_YET' ? 'checked' : ''} required ${isLost ? 'disabled' : ''} data-handover-choice>
                        <span>Not yet <small>I still have it and will hand it in</small></span></label>
                    <label class="choice"><input type="radio" name="finderHandover" value="HANDED_OVER" ${form.finderHandover == 'HANDED_OVER' ? 'checked' : ''} required ${isLost ? 'disabled' : ''} data-handover-choice>
                        <span>Yes, I handed it over <small>to the Lost &amp; Found / Administration office</small></span></label>
                </div>
                <c:if test="${not empty errors.finderHandover}"><p class="field__error"><c:out value="${errors.finderHandover}"/></p></c:if>
            </div>
            <div class="form-grid" data-handover-fields ${form.finderHandover == 'HANDED_OVER' ? '' : 'hidden'}>
                <div class="field field--full ${not empty errors.handoverRecipient ? 'has-error' : ''}">
                    <label for="handoverRecipient">Handed over to (name or desk) <span class="req">*</span></label>
                    <input type="text" id="handoverRecipient" name="handoverRecipient" value="${fn:escapeXml(form.handoverRecipient)}"
                           minlength="2" maxlength="100" placeholder="e.g. Mr. Sharma, Administration front desk">
                    <c:if test="${not empty errors.handoverRecipient}"><p class="field__error"><c:out value="${errors.handoverRecipient}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.handoverDate ? 'has-error' : ''}">
                    <label for="handoverDate">Handover date <span class="req">*</span></label>
                    <input type="date" id="handoverDate" name="handoverDate" max="${today}" value="${fn:escapeXml(form.handoverDate)}">
                    <c:if test="${not empty errors.handoverDate}"><p class="field__error"><c:out value="${errors.handoverDate}"/></p></c:if>
                </div>
                <div class="field ${not empty errors.handoverTime ? 'has-error' : ''}">
                    <label for="handoverTime">Handover time <span class="req">*</span></label>
                    <input type="time" id="handoverTime" name="handoverTime" value="${fn:escapeXml(form.handoverTime)}">
                    <c:if test="${not empty errors.handoverTime}"><p class="field__error"><c:out value="${errors.handoverTime}"/></p></c:if>
                </div>
                <div class="field field--full ${not empty errors.declaration ? 'has-error' : ''}">
                    <label class="checkbox checkbox--declaration">
                        <input type="checkbox" name="declaration" value="1" ${form.declaration ? 'checked' : ''} data-declaration>
                        <span>I declare that I have genuinely handed this item over to the person named above.
                            I understand that a false declaration may lead to action under the university's rules.</span>
                    </label>
                    <c:if test="${not empty errors.declaration}"><p class="field__error"><c:out value="${errors.declaration}"/></p></c:if>
                </div>
                <p class="field__hint field--full">Your declaration is recorded as you give it. The report is marked as officially
                    handed over only after an administrator confirms receiving the item.</p>
            </div>
        </section>

        <div class="form-actions form-actions--sticky">
            <a href="${ctx}${isEdit ? '/item?id=' += editing.id : '/dashboard'}" class="btn btn--ghost">Cancel</a>
            <%-- The complete-report button comes first in the page, so pressing Enter in a field uses it
                 (browsers submit with the first submit button); CSS shows it last. --%>
            <button type="submit" name="submitMode" value="full" class="btn btn--primary btn--lg" data-submit-label
                    data-lost="Submit lost report" data-found="${isEdit ? 'Save complete report' : 'Submit found report'}">
                ${isEdit ? 'Save complete report' : (isLost ? 'Submit lost report' : 'Submit found report')}
            </button>
            <button type="submit" name="submitMode" value="partial" class="btn btn--secondary" data-show-for="FOUND" ${isLost ? 'hidden disabled' : ''}
                    data-partial-submit title="Publish now with the details you have, and complete the rest later">
                <ui:icon name="clock" size="16"/> ${isEdit ? 'Save, still incomplete' : 'Publish as incomplete'}
            </button>
        </div>
        <p class="field__hint form-foot" data-show-for="FOUND" ${isLost ? 'hidden' : ''}>
            <b>Publish as incomplete</b> needs only the item name, category, colour, location and date. It appears in Browse
            with an "incomplete" label, and joins matching once its description is added.
        </p>
    </form>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
