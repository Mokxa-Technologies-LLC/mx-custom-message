# Custom Message plugin for Joget DX 9

Custom Message shows customisable messages, alerts and notifications to the people who use your Joget apps, with no
scripts and no custom HTML. One plugin file adds four parts:

| Part | Where you find it | What it shows |
|---|---|---|
| Custom Message (form field) | Form Builder, palette group **Custom** | An alert box inside a form that can react to other fields |
| Custom Message Menu | Userview Builder, menu group **Custom** | A page of announcements, typed in or read from a form's records |
| Custom Message Formatter | Datalist Builder, column **Formatter** | A column value as a coloured status pill, dot, text or alert |
| Custom Message Banner | Nothing to place: set app environment variables | One banner on top of every page of an app |

![The notice board with the site-wide banner](marketplace/01-notice-board-and-site-banner.png)

## Install

1. Get `custom-message-2.0.0.jar` (Joget DX 9.1 or later; the banner needs 9.1).
2. In Joget, open **Settings > Manage Plugins > Upload Plugin** and upload the jar. The four parts appear at once; no restart.
3. Version 2.0.0 replaces 1.0.0 in place: forms, menus and lists built with 1.0.0 keep working.

## Look and feel (all parts)

- **Type**: Information (blue), Success (green), Warning (amber), Error / Danger (red), Neutral (grey), or Custom colours
  (accent, background and text as #hex values).
- **Style**: Soft callout, Outline, Solid, Full-width banner, Floating toast (notification in a screen corner), Minimal.
- **Icon**: any Font Awesome classes such as `fas fa-bullhorn`; empty uses the icon of the type; `none` hides it.
- **Can be closed**, **Remember when closed** (the message stays hidden in that browser until its text changes) and
  **Hide after N seconds**.

## 1. Custom Message form field

Drag **Custom Message** from the Custom group onto a form. It stores nothing in the record.

- **Title** and **Message** (rich text) accept hash variables such as `#currentUser.firstName#` and `{fieldId}` tokens,
  which show the value of another field and update while the user types.
- **Show when**: always, only when adding, only when editing, add or edit, or only in read-only view.
- **Only when field / Condition / Value**: show the message only when another field equals, contains, is one of, is
  empty, or is greater or less than a value. The condition is checked again in the browser as the user fills in the form.
- **Show from / Show until** (`yyyy-MM-dd` or `yyyy-MM-dd HH:mm`) and **Audience** (usernames, group ids, `loggedIn`,
  `anonymous`, `everyone`).

![Messages react to the amount and the priority while the user types](marketplace/02-form-messages-react-to-fields.png)

![The field's Display Rules in the Form Builder](marketplace/06-form-builder-properties.png)

### Properties

{{props:CustomMessageField}}

## 2. Custom Message Menu

Add **Custom Message** from the Custom menu group in the Userview Builder.

- **Messages come from: Typed in below**: a table of type, title, message, icon, show from/until and audience.
- **Messages come from: Records of a form**: pick a form (for example an Announcements form that business users
  maintain with a CRUD menu), then choose its fields for title, message, type, icon, start date, end date, audience and
  active flag from the drop-downs. Only active records inside their date window and audience are shown.
- **Show the number of messages next to the menu label**: the count leaves out messages the user has closed.
- Layout: one below the other, or cards in 2 to 4 columns.

![Messages typed in the menu settings, shown as cards](marketplace/03-message-cards-page.png)

![Floating toast notifications](marketplace/05-toast-notifications.png)

### Properties

{{props:CustomMessageMenu}}

## 3. Custom Message Formatter

In the Datalist Builder select a column, open **Formatter** and choose **Custom Message Formatter**.

- **Value mapping**: a value (or a comma list, or `*` for any value) gives a type, a label and an icon.
- **Recognise common words**: approved and completed are green, pending and in progress amber, rejected and failed red,
  new and submitted blue, without any mapping.
- Styles: soft pill, solid pill, status dot, coloured text, alert box.

![Status and priority columns](marketplace/04-datalist-status-badges.png)

### Properties

{{props:CustomMessageFormatter}}

## 4. Custom Message Banner (site-wide)

Open the app in the App Composer, go to **Properties > Environment Variables** and add:

| Variable | Required | Meaning |
|---|---|---|
| `cm_banner_message` | yes | The message (rich text; hash variables work, e.g. `#currentUser.firstName#`) |
| `cm_banner_title` | no | Bold text before the message |
| `cm_banner_type` | no | info, success, warning, danger, neutral, or words such as urgent, error, notice |
| `cm_banner_style` | no | banner (default, top of the page), toast, solid, soft |
| `cm_banner_from`, `cm_banner_until` | no | Date window, `yyyy-MM-dd` or `yyyy-MM-dd HH:mm` |
| `cm_banner_audience` | no | Usernames, group ids, `loggedIn`, `anonymous` |
| `cm_banner_dismissible` | no | `false` keeps the banner on screen |

The banner shows on every userview page of that app from the next page load. Clear `cm_banner_message` to remove it.

## Sample application

Import `CustomMessage-SampleApp-msgdemo.jwa` in **Settings > Manage Apps > Import App** (install the plugin first). It
contains an Announcements form and list, a Purchase Request form with four message fields, a notice board, a tips page,
a toast page and the banner variables, with demo records. Open the **Notice board** menu after importing.

## Examples

1. **Approval warning**: on a request form, a red message with Only when field `amount`, Condition is greater than,
   Value `10000`, and the message `{amount} needs finance approval`.
2. **Welcome note on new records**: an information message, Show when Adding a new record, title
   `Hello #currentUser.firstName#`, Can be closed and Remember when closed ticked.
3. **Maintenance notice for one weekend**: banner variables with `cm_banner_type` = `warning`, `cm_banner_from` =
   `2026-12-19 18:00`, `cm_banner_until` = `2026-12-21`.

## Troubleshooting

- **A message does not appear**: check Show when, the date window (server time) and the audience. A closed message
  with Remember when closed stays hidden in that browser until its text changes.
- **The banner does not appear**: the app must be published, `cm_banner_message` must not be empty, and the page must be
  a userview page (`/web/userview/...`). It is not shown in the console or the builders.
- **HTML is removed from a message**: scripts, event handlers and `javascript:` links are always removed for safety.

## Limitations

- Joget stores an empty column in the form's table for each Custom Message field id (as it does for its own Custom
  HTML element); nothing is written to it.
- Tested on Joget DX 9.1.2.2 Enterprise with the Universal theme. Not tested: Joget 8, other themes, clustered servers,
  the Joget mobile app.
- Closed-message memory is per browser (local storage), not per user account.
