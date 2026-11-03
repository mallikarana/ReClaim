/*
 * ReClaim - small progressive enhancements.
 * Every page works without JavaScript; these only improve the experience.
 * All server-side validation still happens in the Java service layer.
 */
(function () {
    'use strict';

    // Mobile navigation toggle
    var toggle = document.querySelector('[data-nav-toggle]');
    var nav = document.querySelector('[data-nav]');
    if (toggle && nav) {
        toggle.addEventListener('click', function () {
            var open = nav.classList.toggle('is-open');
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        });
    }

    // Dismissible flash messages
    document.querySelectorAll('[data-dismiss]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var alert = btn.closest('.alert');
            if (alert) alert.remove();
        });
    });

    // Show / hide password
    document.querySelectorAll('[data-toggle-password]').forEach(function (btn) {
        btn.addEventListener('click', function () {
            var input = document.getElementById(btn.getAttribute('data-toggle-password'));
            if (!input) return;
            var show = input.type === 'password';
            input.type = show ? 'text' : 'password';
            btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
        });
    });

    // Password strength meter
    document.querySelectorAll('[data-strength]').forEach(function (input) {
        var meter = input.closest('.field').querySelector('[data-strength-meter] span');
        if (!meter) return;
        input.addEventListener('input', function () {
            var v = input.value, score = 0;
            if (v.length >= 8) score++;
            if (v.length >= 12) score++;
            if (/[a-zA-Z]/.test(v) && /\d/.test(v)) score++;
            if (/[^a-zA-Z0-9]/.test(v)) score++;
            var colours = ['#e11d48', '#f59e0b', '#eab308', '#10b981', '#059669'];
            meter.style.width = (v.length ? Math.max(score, 1) * 25 : 0) + '%';
            meter.style.background = colours[score];
        });
    });

    // Confirm password must match
    document.querySelectorAll('[data-match]').forEach(function (input) {
        var other = document.getElementById(input.getAttribute('data-match'));
        function check() {
            input.setCustomValidity(input.value && other && input.value !== other.value ? 'Passwords do not match.' : '');
        }
        input.addEventListener('input', check);
        if (other) other.addEventListener('input', check);
    });

    // Browser-side validation: show the native hints, focus the first invalid field.
    // "Publish as incomplete" skips it: the server checks the minimum details.
    // If the only invalid fields are hidden, the browser could not point at them and the
    // button would seem dead, so the form is sent and the server reports what is missing.
    document.querySelectorAll('form[data-validate]').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            var partial = e.submitter && e.submitter.hasAttribute('data-partial-submit');
            if (!partial && !form.checkValidity()) {
                var visible = Array.prototype.some.call(form.elements, function (f) {
                    return f.willValidate && !f.checkValidity() && f.getClientRects().length > 0;
                });
                if (visible) {
                    e.preventDefault();
                    form.reportValidity();
                    return;
                }
            }
            var submit = e.submitter || form.querySelector('button[type=submit]');
            if (submit) {
                // Prevent double submission
                setTimeout(function () { submit.disabled = true; submit.setAttribute('data-busy', ''); }, 0);
            }
        });
    });

    // Re-enable a button disabled above when the page is restored with the Back button
    window.addEventListener('pageshow', function () {
        document.querySelectorAll('form[data-validate] button[data-busy]').forEach(function (b) {
            b.disabled = false;
            b.removeAttribute('data-busy');
        });
    });

    // Character counter for textareas
    document.querySelectorAll('[data-counter]').forEach(function (area) {
        var counter = document.querySelector('[data-counter-for="' + area.id + '"]');
        if (!counter) return;
        var max = parseInt(area.getAttribute('maxlength'), 10) || 1000;
        function update() {
            counter.textContent = area.value.length + ' / ' + max;
            counter.classList.toggle('is-near', area.value.length > max * 0.9);
        }
        area.addEventListener('input', update);
        update();
    });

    // Report form: switch LOST / FOUND theme and texts without reloading
    var reportForm = document.querySelector('[data-report-form]');
    if (reportForm) {
        var applyType = function (type) {
            var lost = type === 'LOST';
            reportForm.classList.toggle('theme-lost', lost);
            reportForm.classList.toggle('theme-found', !lost);
            document.querySelectorAll('[data-lost][data-found]').forEach(function (el) {
                el.textContent = el.getAttribute(lost ? 'data-lost' : 'data-found');
            });
            var title = document.querySelector('[data-type-title]');
            if (title) document.title = title.textContent + ' · ReClaim';
        };
        reportForm.querySelectorAll('input[name=type]').forEach(function (radio) {
            radio.addEventListener('change', function () { applyType(radio.value); showFor(radio.value); });
        });

        var currentType = function () {
            var fixed = reportForm.querySelector('[data-fixed-type]');
            if (fixed) return fixed.value;
            var checked = reportForm.querySelector('input[name=type]:checked');
            return checked ? checked.value : 'LOST';
        };

        // Handover: the details are needed only when the finder says it was handed over
        var handoverFields = reportForm.querySelector('[data-handover-fields]');
        var refreshHandover = function () {
            if (!handoverFields) return;
            var chosen = reportForm.querySelector('[data-handover-choice]:checked');
            var on = !!chosen && chosen.value === 'HANDED_OVER' && currentType() === 'FOUND';
            handoverFields.hidden = !on;
            handoverFields.querySelectorAll('input').forEach(function (f) { f.disabled = !on; f.required = on; });
        };
        reportForm.querySelectorAll('[data-handover-choice]').forEach(function (r) { r.addEventListener('change', refreshHandover); });

        // Sections for one report type only. Hidden fields are disabled, so they
        // are neither validated nor sent.
        var showFor = function (type) {
            reportForm.querySelectorAll('[data-show-for]').forEach(function (el) {
                var on = el.getAttribute('data-show-for') === type;
                el.hidden = !on;
                el.querySelectorAll('input, textarea, select').forEach(function (f) { f.disabled = !on; });
                if (el.tagName === 'BUTTON') el.disabled = !on;
            });
            refreshHandover();
        };

        // Location: some places need a name, e.g. which hostel
        var locSelect = reportForm.querySelector('[data-location-select]');
        var locDetail = reportForm.querySelector('[data-location-detail]');
        var refreshLocation = function () {
            var opt = locSelect.options[locSelect.selectedIndex];
            var needs = !!opt && opt.hasAttribute('data-needs-detail');
            var input = locDetail.querySelector('input');
            locDetail.hidden = !needs;
            input.disabled = !needs;
            input.required = needs;
            if (needs) {
                locDetail.querySelector('[data-location-detail-label]').textContent = opt.getAttribute('data-detail-hint');
                input.placeholder = opt.getAttribute('data-detail-hint');
            }
        };
        if (locSelect && locDetail) {
            locSelect.addEventListener('change', refreshLocation);
            refreshLocation();
        }

        // Time range: "not sure" disables it; otherwise both ends, end not before start
        var tStart = reportForm.querySelector('[data-time-start]');
        var tEnd = reportForm.querySelector('[data-time-end]');
        var tUnknown = reportForm.querySelector('[data-time-unknown]');
        var refreshTime = function () {
            var off = tUnknown.checked;
            tStart.disabled = off;
            tEnd.disabled = off;
            if (off) { tStart.value = ''; tEnd.value = ''; }
            var any = !off && (tStart.value || tEnd.value);
            tStart.required = !!any;
            tEnd.required = !!any;
            tEnd.setCustomValidity(!off && tStart.value && tEnd.value && tEnd.value < tStart.value
                ? 'The end time cannot be earlier than the start time.' : '');
        };
        if (tStart && tEnd && tUnknown) {
            [tStart, tEnd, tUnknown].forEach(function (el) {
                el.addEventListener('input', refreshTime);
                el.addEventListener('change', refreshTime);
            });
            refreshTime();
        }

        // Description: at least 10 characters after trimming spaces at both ends
        var desc = reportForm.querySelector('[data-min-trimmed]');
        if (desc) {
            var min = parseInt(desc.getAttribute('data-min-trimmed'), 10);
            var checkDesc = function () {
                var n = desc.value.trim().length;
                var message = '';
                if (n === 0) message = 'Please enter a description of at least ' + min + ' characters.';
                else if (n < min) message = 'Please enter at least ' + min + ' characters (spaces at the ends do not count).';
                desc.setCustomValidity(message);
            };
            desc.addEventListener('input', checkDesc);
            checkDesc();
        }

        showFor(currentType());
    }

    // Confirmation on individual submit buttons (e.g. approving a claim)
    document.querySelectorAll('[data-confirm-click]').forEach(function (btn) {
        btn.addEventListener('click', function (e) {
            if (!window.confirm(btn.getAttribute('data-confirm-click'))) e.preventDefault();
        });
    });

    // Image picker: size/type check and live preview
    document.querySelectorAll('[data-image-input]').forEach(function (input) {
        var zone = input.closest('[data-dropzone]');
        var preview = zone.querySelector('.dropzone__preview');
        var error = zone.parentElement.querySelector('[data-image-error]');
        var maxBytes = parseInt(input.getAttribute('data-max-bytes'), 10);
        var allowed = ['image/jpeg', 'image/png', 'image/gif', 'image/webp'];

        function fail(message) {
            input.value = '';
            zone.classList.remove('has-file');
            preview.hidden = true;
            error.textContent = message;
            error.hidden = false;
        }

        input.addEventListener('change', function () {
            error.hidden = true;
            var file = input.files && input.files[0];
            if (!file) { zone.classList.remove('has-file'); preview.hidden = true; return; }
            if (allowed.indexOf(file.type) === -1) return fail('Only JPG, PNG, GIF or WEBP images are allowed.');
            if (file.size > maxBytes) return fail('This photo is ' + (file.size / 1048576).toFixed(1) + ' MB. Please choose one under 5 MB.');
            var reader = new FileReader();
            reader.onload = function (e) {
                preview.src = e.target.result;
                preview.hidden = false;
                zone.classList.add('has-file');
            };
            reader.readAsDataURL(file);
        });
        ['dragenter', 'dragover'].forEach(function (evt) {
            zone.addEventListener(evt, function () { zone.classList.add('is-dragover'); });
        });
        ['dragleave', 'drop'].forEach(function (evt) {
            zone.addEventListener(evt, function () { zone.classList.remove('is-dragover'); });
        });
    });

    // Confirmation before irreversible-looking actions
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
        form.addEventListener('submit', function (e) {
            if (!window.confirm(form.getAttribute('data-confirm'))) e.preventDefault();
        });
    });

    // Browse filters: apply immediately when a select or pill changes
    document.querySelectorAll('[data-autosubmit]').forEach(function (el) {
        el.addEventListener('change', function () { el.form.submit(); });
    });
})();
