package com.mokxa.joget.custommessage;

/** One message to show. Title and body are HTML that the caller has already escaped or sanitised. */
final class Message {
    String type = "info";        // info, success, warning, danger, neutral, custom
    String style = "soft";       // soft, outline, solid, banner, toast, minimal
    String titleHtml = "";
    String bodyHtml = "";
    String icon = "";            // "" = icon of the type, "none" = no icon, else Font Awesome classes
    boolean dismissible;
    boolean rememberDismiss;
    int autoHideSeconds;
    String key = "";             // identity used to remember a dismissal
    String accent = "";          // custom colours (type "custom"): #rrggbb
    String background = "";
    String textColor = "";
    String extraClass = "";
    String domId = "";
    String position = "top-right"; // toast position
    boolean hidden;              // rendered hidden (a form condition shows it later)
}
