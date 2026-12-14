# PLAN - Custom Message plugin v2.0.0 (redevelopment)

## Problem
Show customisable messages, alerts and notifications to users of Joget DX 9.1.2.2 apps: inside forms, as a page in a
userview, in datalist cells, and (new) as a site-wide banner, configured by app designers without scripts.
v1.0.0 exists in AI-Joget/plugins/custom-message (works, installed on :8081, demo app msgdemo). v2 rebuilds it on the
skill's Joget 9 template and jogetoss conventions and closes v1's gaps.

## Plugin types (one bundle, one Activator)
| Class | Type / base | Why |
|---|---|---|
| CustomMessageField | Form Field Element (`Element` + `FormBuilderPaletteElement`) | message inside a form, reacts to fields |
| CustomMessageMenu | Userview Menu (`UserviewMenu`) | notice-board page, typed in or read from a form table |
| CustomMessageFormatter | Datalist Column Formatter (`DataListColumnFormatDefault`) | status pills/dots/alerts in lists |
| CustomMessageBanner (NEW, optional) | UI HTML Injector (`UiHtmlInjectorPluginAbstract`, 9.1 only) | one banner on every userview page of an app, no menu needed |
Rejected: Hash Variable (cannot style/condition), Userview Theme (replaces the app's theme), Process Tool (no UI surface), Web Filter (overkill).

## Approach / changes vs v1
- Pom from `templates/process-tool-and-form-element` (Java 17, jakarta, explicit Import-Package allow-list, Joget-Name headers); version 2.0.0.
- Keep v1 rendering, safety (Jsoup relaxed whitelist, escaping, #hex colours, class whitelists), conditions, tokens, date window, audience.
- Menu, table source: field mappings become selectboxes loaded from `form/columns/options` (pattern from form-data-archive-tool) instead of free text.
- Menu count badge skips messages the user has dismissed (count recomputed in the browser).
- Banner injector: active on `/web/userview/**`; reads the current app's environment variables `cm_banner_message`
  (required), `cm_banner_title`, `cm_banner_type`, `cm_banner_from`, `cm_banner_until`, `cm_banner_audience`;
  dismissible, remembered per message text. Injectors are server-wide in Joget 9.1 and take no settings, hence env vars.
- Pure logic stays in `MessageUtil` (unit tested); Joget calls in `Runtime`.

## Properties
Same as v1 (see v1 README: type, style, title, rich message, icon, custom colours, dismiss/remember, auto-hide, toast
position, show-when mode, condition field/operator/value, show from/until, audience; menu: source, page texts, layout,
count badge, table mappings; formatter: mapping grid, auto words, style, icon, case, tooltip, empty handling).

## Reuse
jogetoss: UUIDGenerator template (pom/Activator, Apache-2.0), form-data-archive-tool (column options), joget-maintenance-mode
MaintenanceBannerUiHtmlInjector (injector shape). Own v1 code reused (ours).

## Deliverables requested
Not stated by the user - asked at confirmation (sample app .jwa, marketplace screenshots, how-to .docx).

## Credentials
None (no external service).

## Test plan
Unit tests (JUnit 5) for conditions, types, dates, audience, tokens, rendering safety, cell, banner config parsing.
Sandbox `run-all`: build+tests in Docker Maven, install in Dockerised Joget 9 on 127.0.0.1:18080, screenshots incl.
property editors. Then install on local :8081 and re-run build/msgdemo/e2e.js (+ banner check).

## Risks / assumptions / open questions
- Docker Desktop is NOT running now: the sandbox cannot run until it is started.
- Joget 9 sandbox needs `sandbox.py builder-build` (marked untested by the skill authors), amd64 images emulated on Apple
  Silicon (slow, ~5 GB). Fallback: build with local Maven (Joget 9.1.2.2 jars in ~/.m2, proven with v1) and test on :8081.
- Injector API exists in 9.1.2.2 (`UiHtmlInjectorPlugin`: getInjectUrlPatterns, getHtml, isIncludeForAjaxThemePageSwitching).
- Same class names as v1: installing v2 replaces v1; existing msgdemo config keeps working.

## Not verified
Joget 8 compatibility (not a target); cluster behaviour; mobile app; the banner in the console pages (userview only).

## KB freshness
refresh.py: fresh, 173 repos, checked 2026-12-08.

## Revision log
- r1 2026-12-08 initial plan.
- r2 2026-12-08 user: "Approve (Recommended)"; test env "Local first"; deliverables: sample app, marketplace shots, how-to docx
  (the answer also ticked "None"; read as the three named deliverables). Built with local Maven, tested on :8081.

## Result (2026-12-08)
- Build: local Maven, Java 17, `target/custom-message-2.0.0.jar` (47 KB). Unit tests: 9 run, 0 failed, 0 skipped.
- Installed on local Joget 9.1.2.2 (:8081), replacing 1.0.0; all 4 classes registered at 2.0.0.
- Browser test (build/msgdemo/e2e.js): banner at top of body, closes and stays closed; badge 3 -> 2 after closing a
  message; v1 behaviour unchanged (conditions, tokens, toasts, audience, date window, formatter); no page errors.
- Fix found during testing: the injector must read `jakarta.servlet.forward.request_uri` (userviews are forwarded to JSP).
- Deviation: Docker sandbox not used (Docker Desktop off; user chose "Local first"); `sandbox.py deliver` not used, the
  same deliverables were made against :8081 (export with data, puppeteer shots, docgen.py renderer).
- Not verified: Docker/sandbox build, Joget 8, other themes, cluster, mobile app.
