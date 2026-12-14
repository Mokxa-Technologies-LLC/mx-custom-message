# Custom Message plugin for Joget DX 9 (v2.0.0)

One jar (`target/custom-message-2.0.0.jar`, no extra libraries, Java 17, Joget 9.1+) that shows customisable messages,
alerts and notifications in four places. Rebuilt in v2 with the hs-joget-plugin-dev skill (plan: `PLAN.md`).

| Where | Plugin | Find it in |
|---|---|---|
| Form | `com.mokxa.joget.custommessage.CustomMessageField` | Form Builder → **Custom → Custom Message** |
| Userview menu | `com.mokxa.joget.custommessage.CustomMessageMenu` | Userview Builder → **Custom → Custom Message** |
| Datalist column | `com.mokxa.joget.custommessage.CustomMessageFormatter` | Column → Formatter → **Custom Message Formatter** |
| Every userview page | `com.mokxa.joget.custommessage.CustomMessageBanner` (UI HTML Injector) | App environment variables `cm_banner_*` |

## Look
- **Types**: Information (blue), Success (green), Warning (amber), Error/Danger (red), Neutral (grey), Custom colours
  (accent, background, text as `#hex`).
- **Styles**: Soft callout, Outline, Solid, Full-width banner, Floating **toast** (6 corner/centre positions, stacked,
  Esc closes), Minimal.
- Font Awesome icon (empty = the type's icon, `none` = no icon), extra CSS classes.
- **Can be closed**, **Remember when closed** (stays hidden in that browser until the text changes),
  **Hide after N seconds**.

## 1. Custom Message form field
- Title (text) and Message (rich text). Both take hash variables (`#currentUser.firstName#`) and `{fieldId}` tokens
  (another field's value, updated while the user types).
- **Show when**: always / adding / editing / add or edit / read-only view.
- **Only when field … condition … value**: equals, does not equal, contains, is one of, is empty, greater/less than…
  Checked on the server, and again in the browser as the user changes the field.
- **Show from / until** (`yyyy-MM-dd` or `yyyy-MM-dd HH:mm`) and **Audience** (usernames, group ids, `loggedIn`,
  `anonymous`, `everyone`).
- Stores nothing (no column is created).

## 2. Custom Message Menu
A page of messages, one below the other or as cards in 2–4 columns, with page title, intro, empty-state text, and
optionally the **number of current messages** next to the menu label.
- **Typed in**: a grid of type, title, message (basic HTML), icon, show from/until, audience.
- **Records of a form**: an "Announcements" CRUD that business users maintain. Map the field ids for title, message,
  type, icon, start, end, audience and active flag; sort, maximum count, show date created, rich text on/off.
  Type values may be type names or words such as `urgent`, `error`, `notice`.

## 3. Custom Message Formatter
Shows a column value as a soft pill, solid pill, status dot, coloured text or alert box.
- **Value mapping** grid: value (or comma list, or `*`) → type, label, icon.
- **Recognise common words**: approved/completed → green, pending/in progress → amber, rejected/failed → red,
  new/submitted → blue.
- Default type, type icon, text case (as stored / Title / UPPER), tooltip (`{value}`), hide or text when empty.

## 4. Custom Message Banner (new in 2.0.0)
A banner on top of every userview page of an app, set in **App Composer → Properties → Environment Variables**:
`cm_banner_message` (required, rich text + hash variables), `cm_banner_title`, `cm_banner_type`, `cm_banner_style`
(banner/toast/solid/soft), `cm_banner_from`, `cm_banner_until`, `cm_banner_audience`, `cm_banner_dismissible` (`false`).

## Changes in 2.0.0
- New site-wide banner (above).
- Menu "Records of a form": field mappings are drop-downs of the form's columns.
- Menu count badge leaves out messages the user has closed.
- Bundle built on the jogetoss Joget 9 template: Java 17, explicit Import-Package allow-list.

## Safety
- Rich text is cleaned with Joget's relaxed HTML whitelist (no scripts, event handlers, `javascript:` links). Hash
  variable values and `{field}` values are HTML-escaped. Record text is escaped unless "rich text" is ticked, and then
  it is cleaned too.
- Type, style and position are checked against fixed lists. Colours must be `#hex`. Icon and CSS class settings keep
  only letters, digits, `_`, `-`.

## Build / install
```
mvn clean package -Djoget.version=9.1.2.2     # needs the Joget 9.1.2.2 jars in ~/.m2
```
Upload `target/custom-message-2.0.0.jar` in **Settings → Manage Plugins**, or copy it to `wflow/app_plugins`.

Demo app `msgdemo`: http://localhost:8081/jw/web/userview/msgdemo/msgdemo/_/board
(browser test: `build/msgdemo/e2e.js`; banner variables: `build/msgdemo/envvars.js`).

Deliverables in `deliverables/`: sample app `CustomMessage-SampleApp-msgdemo.jwa` (with demo data),
`marketplace/*.png` (1280x800), `Custom-Message-How-To-Use.docx` (built by `build/msgdemo/makedoc.py`).
