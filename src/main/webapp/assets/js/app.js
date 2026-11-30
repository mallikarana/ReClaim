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

    // Report form. Report Lost and Report Found are separate pages: the type is
    // fixed by the page (hidden field), so the form only adapts its own sections.
    var reportForm = document.querySelector('[data-report-form]');
    if (reportForm) {
        var currentType = function () {
            var fixed = reportForm.querySelector('[data-fixed-type]');
            return fixed ? fixed.value : 'LOST';
        };

        // Never bring back half-filled data when the page is restored from the
        // browser's back/forward cache (e.g. after switching Report Lost <-> Found).
        window.addEventListener('pageshow', function (e) {
            if (e.persisted && !document.querySelector('.alert--error')) reportForm.reset();
        });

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

    // ---------------------------------------------------------------------
    //  Notifications: bell badge, dropdown, AJAX polling every 30 seconds
    //  The data always comes from the server (MariaDB); the browser keeps only
    //  the id of the newest notification it has already shown, to avoid
    //  showing the same pop-up twice.
    // ---------------------------------------------------------------------
    var notif = document.querySelector('[data-notif]');
    if (notif && window.fetch) {
        var POLL_MS = 30000;
        var SEEN_KEY = 'reclaim.notif.lastSeenId';
        var bell = notif.querySelector('[data-notif-toggle]');
        var badge = notif.querySelector('[data-notif-count]');
        var panel = notif.querySelector('[data-notif-panel]');
        var list = notif.querySelector('[data-notif-list]');
        var readAll = notif.querySelector('[data-notif-read-all]');
        var toasts = document.querySelector('[data-toasts]');
        var csrfMeta = document.querySelector('meta[name="csrf-token"]');
        var stopped = false;
        var lastSeen = null;
        try { lastSeen = parseInt(sessionStorage.getItem(SEEN_KEY), 10); } catch (ignore) { /* storage unavailable */ }
        if (isNaN(lastSeen)) lastSeen = null;

        var ICONS = {
            zap: '<polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/>',
            help: '<circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/>',
            check: '<path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/>',
            'x-circle': '<circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/>',
            refresh: '<polyline points="1 4 1 10 7 10"/><path d="M3.51 15a9 9 0 1 0 2.13-9.36L1 10"/>'
        };
        var svg = function (name) {
            return '<svg class="icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
                'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + (ICONS[name] || ICONS.refresh) + '</svg>';
        };
        var el = function (tag, cls, text) {
            var e = document.createElement(tag);
            if (cls) e.className = cls;
            if (text) e.textContent = text; // textContent: notification text is never parsed as HTML
            return e;
        };

        var setCount = function (n) {
            badge.textContent = n > 99 ? '99+' : String(n);
            badge.hidden = n <= 0;
            bell.setAttribute('aria-label', 'Notifications' + (n > 0 ? ' (' + n + ' unread)' : ''));
        };

        var renderList = function (items) {
            list.innerHTML = '';
            if (!items.length) {
                list.appendChild(el('li', 'notif__empty', 'No notifications yet.'));
                return;
            }
            items.forEach(function (n) {
                var li = el('li', 'notif__item' + (n.read ? '' : ' is-unread') + ' notif__item--' + n.type);
                var a = el('a', 'notif__link');
                a.href = n.url;
                var icon = el('span', 'notif__icon');
                icon.innerHTML = svg(n.icon);
                var body = el('span', 'notif__body');
                body.appendChild(el('span', 'notif__title', n.title));
                body.appendChild(el('span', 'notif__msg', n.message));
                var meta = el('span', 'notif__meta', n.time + (n.reference ? ' · ' + n.reference : ''));
                meta.title = n.date;
                body.appendChild(meta);
                a.appendChild(icon);
                a.appendChild(body);
                li.appendChild(a);
                list.appendChild(li);
            });
        };

        var toast = function (n, extra) {
            if (!toasts) return;
            var t = el('div', 'toast toast--' + n.type);
            t.setAttribute('role', 'status');
            var icon = el('span', 'toast__icon');
            icon.innerHTML = svg(n.icon);
            var body = el('div', 'toast__body');
            body.appendChild(el('b', null, n.title));
            body.appendChild(el('p', null, n.message));
            if (extra > 0) body.appendChild(el('small', null, '+ ' + extra + ' more new notification' + (extra > 1 ? 's' : '')));
            var open = el('a', 'btn btn--primary btn--xs', 'View');
            open.href = n.url;
            body.appendChild(open);
            var close = el('button', 'toast__close', '×');
            close.type = 'button';
            close.setAttribute('aria-label', 'Dismiss');
            close.addEventListener('click', function () { t.remove(); });
            t.appendChild(icon);
            t.appendChild(body);
            t.appendChild(close);
            toasts.appendChild(t);
            setTimeout(function () { t.classList.add('is-leaving'); setTimeout(function () { t.remove(); }, 400); }, 9000);
        };

        var apply = function (data) {
            setCount(data.unread);
            if (!panel.hidden) renderList(data.items);
            // Live update: pop up notifications that arrived since the last check
            if (lastSeen !== null && data.latestId > lastSeen) {
                var fresh = data.items.filter(function (n) { return n.id > lastSeen && !n.read; });
                if (fresh.length) toast(fresh[0], fresh.length - 1);
            }
            if (lastSeen === null || data.latestId > lastSeen) {
                lastSeen = data.latestId;
                try { sessionStorage.setItem(SEEN_KEY, String(lastSeen)); } catch (ignore) { /* storage unavailable */ }
            }
        };

        var request = function (url, body) {
            var options = {
                method: body ? 'POST' : 'GET',
                credentials: 'same-origin',
                cache: 'no-store',
                headers: { 'X-Requested-With': 'fetch', 'Accept': 'application/json' }
            };
            if (body) {
                options.headers['Content-Type'] = 'application/x-www-form-urlencoded';
                options.body = body;
            }
            return fetch(url, options).then(function (r) {
                if (r.status === 401) { stopped = true; return null; } // logged out: stop polling
                var type = r.headers.get('Content-Type') || '';
                if (!r.ok || type.indexOf('application/json') === -1) return null;
                return r.json();
            }).then(function (data) {
                if (data) apply(data);
                return data;
            }).catch(function () { return null; /* network hiccup: try again at the next poll */ });
        };
        var poll = function () { if (!stopped) return request(notif.getAttribute('data-poll-url')); };

        var openPanel = function (open) {
            panel.hidden = !open;
            bell.setAttribute('aria-expanded', open ? 'true' : 'false');
            if (open) poll();
        };
        bell.addEventListener('click', function (e) {
            e.preventDefault();
            openPanel(panel.hidden);
        });
        document.addEventListener('click', function (e) {
            if (!panel.hidden && !notif.contains(e.target)) openPanel(false);
        });
        document.addEventListener('keydown', function (e) {
            if (e.key === 'Escape' && !panel.hidden) { openPanel(false); bell.focus(); }
        });
        if (readAll) {
            readAll.addEventListener('click', function () {
                var token = csrfMeta ? csrfMeta.getAttribute('content') : '';
                request(notif.getAttribute('data-read-all-url'), 'csrfToken=' + encodeURIComponent(token));
            });
        }

        poll();
        setInterval(function () { if (!document.hidden) poll(); }, POLL_MS);
        document.addEventListener('visibilitychange', function () { if (!document.hidden) poll(); });
    }
})();
