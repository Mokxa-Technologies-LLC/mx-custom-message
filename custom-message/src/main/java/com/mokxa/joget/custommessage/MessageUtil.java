package com.mokxa.joget.custommessage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rendering and rule helpers with no Joget runtime dependency (unit tested). */
final class MessageUtil {

    private MessageUtil() {
    }

    static final String[] TYPES = {"info", "success", "warning", "danger", "neutral", "custom"};
    static final String[] STYLES = {"soft", "outline", "solid", "banner", "toast", "minimal"};

    /** accent, background, text. */
    private static final Map<String, String[]> PALETTE = new LinkedHashMap<>();
    private static final Map<String, String> ICONS = new LinkedHashMap<>();
    private static final Map<String, String> SYNONYMS = new LinkedHashMap<>();

    static {
        PALETTE.put("info", new String[]{"#2563eb", "#eff6ff", "#1e3a8a"});
        PALETTE.put("success", new String[]{"#16a34a", "#f0fdf4", "#14532d"});
        PALETTE.put("warning", new String[]{"#d97706", "#fffbeb", "#78350f"});
        PALETTE.put("danger", new String[]{"#dc2626", "#fef2f2", "#7f1d1d"});
        PALETTE.put("neutral", new String[]{"#475569", "#f8fafc", "#1e293b"});
        ICONS.put("info", "fas fa-info-circle");
        ICONS.put("success", "fas fa-check-circle");
        ICONS.put("warning", "fas fa-exclamation-triangle");
        ICONS.put("danger", "fas fa-times-circle");
        ICONS.put("neutral", "fas fa-bell");
        ICONS.put("custom", "fas fa-bullhorn");
        for (String s : new String[]{"information", "notice", "note", "tip", "new", "open", "submitted", "draft", "primary"}) {
            SYNONYMS.put(s, "info");
        }
        for (String s : new String[]{"ok", "done", "complete", "completed", "approved", "active", "paid", "resolved",
                "closed", "yes", "true", "pass", "passed", "valid"}) {
            SYNONYMS.put(s, "success");
        }
        for (String s : new String[]{"warn", "alert", "pending", "in progress", "on hold", "hold", "review", "due",
                "overdue", "expiring", "medium", "caution"}) {
            SYNONYMS.put(s, "warning");
        }
        for (String s : new String[]{"error", "critical", "urgent", "high", "rejected", "failed", "fail", "cancelled",
                "canceled", "expired", "blocked", "invalid", "no", "false", "danger"}) {
            SYNONYMS.put(s, "danger");
        }
        for (String s : new String[]{"default", "secondary", "low", "inactive", "archived", "other", "general"}) {
            SYNONYMS.put(s, "neutral");
        }
    }

    // ------------------------------------------------------------------ small helpers

    static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    static boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }

    static String html(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': b.append("&amp;"); break;
                case '<': b.append("&lt;"); break;
                case '>': b.append("&gt;"); break;
                case '"': b.append("&quot;"); break;
                case '\'': b.append("&#39;"); break;
                default: b.append(c);
            }
        }
        return b.toString();
    }

    /** Escapes plain text and turns line breaks into &lt;br&gt;. */
    static String textToHtml(String s) {
        return html(s == null ? "" : s.trim()).replace("\r\n", "\n").replace("\n", "<br>");
    }

    /** Keeps only characters allowed in CSS class lists. */
    static String cssClasses(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("[^A-Za-z0-9_\\- ]", "").replaceAll("\\s+", " ").trim();
    }

    private static final Pattern COLOR = Pattern.compile("^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$");

    /** Returns the colour when it is a #hex value, otherwise "". */
    static String color(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return COLOR.matcher(t).matches() ? t : "";
    }

    static int parseInt(String s, int dflt) {
        try {
            return blank(s) ? dflt : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    static String oneOf(String v, String[] allowed, String dflt) {
        if (v != null) {
            for (String a : allowed) {
                if (a.equals(v.trim())) {
                    return a;
                }
            }
        }
        return dflt;
    }

    /** Maps a free value (a type name or a status word such as "approved") to a message type; "" when unknown. */
    static String typeOf(String value) {
        if (value == null) {
            return "";
        }
        String v = value.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ');
        if (PALETTE.containsKey(v) || "custom".equals(v)) {
            return v;
        }
        String s = SYNONYMS.get(v);
        return s == null ? "" : s;
    }

    static String defaultIcon(String type) {
        String i = ICONS.get(type);
        return i == null ? ICONS.get("info") : i;
    }

    static String[] palette(String type) {
        String[] p = PALETTE.get(type);
        return p == null ? PALETTE.get("info") : p;
    }

    static String key(String... parts) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (String p : parts) {
                md.update(str(p).getBytes(StandardCharsets.UTF_8));
                md.update((byte) 0);
            }
            byte[] d = md.digest();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                b.append(String.format("%02x", d[i]));
            }
            return b.toString();
        } catch (Exception e) {
            return Integer.toHexString(String.join("|", parts).hashCode());
        }
    }

    // ------------------------------------------------------------------ dates

    private static final String[] DATE_FORMATS = {
        "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd HH:mm", "yyyy-MM-dd",
        "dd/MM/yyyy HH:mm", "dd/MM/yyyy", "dd-MM-yyyy"
    };

    /** Parses a date; null when empty or not understood. A plain date means the start of that day. */
    static Date parseDate(String s) {
        if (blank(s)) {
            return null;
        }
        String t = s.trim();
        if (t.length() > 19 && t.charAt(10) == ' ' && t.charAt(19) == '.') {
            t = t.substring(0, 19);
        }
        for (String f : DATE_FORMATS) {
            SimpleDateFormat sdf = new SimpleDateFormat(f, Locale.ROOT);
            sdf.setLenient(false);
            try {
                Date d = sdf.parse(t);
                if (sdf.format(d).length() == t.length()) {
                    return d;
                }
            } catch (ParseException ignore) {
                // try next
            }
        }
        return null;
    }

    /** True when now is inside [from, to]. A "to" given as a plain date includes that whole day. */
    static boolean inWindow(String from, String to, Date now) {
        Date f = parseDate(from);
        if (f != null && now.before(f)) {
            return false;
        }
        Date t = parseDate(to);
        if (t != null) {
            if (to.trim().length() == 10) {
                t = new Date(t.getTime() + 24L * 3600 * 1000 - 1);
            }
            return !now.after(t);
        }
        return true;
    }

    // ------------------------------------------------------------------ audience

    /**
     * Audience list: comma/semicolon separated usernames and group ids, or the words "everyone", "loggedIn",
     * "anonymous". Empty = everyone.
     */
    static boolean inAudience(String audience, String username, boolean anonymous, Collection<String> groupIds) {
        if (blank(audience)) {
            return true;
        }
        Collection<String> groups = groupIds == null ? Collections.emptyList() : groupIds;
        for (String raw : audience.split("[,;]")) {
            String a = raw.trim();
            if (a.isEmpty()) {
                continue;
            }
            if ("everyone".equalsIgnoreCase(a) || "all".equalsIgnoreCase(a)) {
                return true;
            }
            if ("loggedIn".equalsIgnoreCase(a) && !anonymous) {
                return true;
            }
            if ("anonymous".equalsIgnoreCase(a) && anonymous) {
                return true;
            }
            if (!anonymous && a.equals(username)) {
                return true;
            }
            if (!anonymous && groups.contains(a)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ conditions

    static final String[] OPERATORS = {"always", "equals", "notEquals", "contains", "notContains", "in", "notIn",
        "empty", "notEmpty", "greaterThan", "lessThan"};

    /** Same rules as the browser copy in customMessageField.ftl. Multi values are separated by ';'. */
    static boolean test(String operator, String actual, String expected) {
        String op = oneOf(operator, OPERATORS, "always");
        String a = actual == null ? "" : actual.trim();
        String e = expected == null ? "" : expected.trim();
        List<String> parts = new ArrayList<>();
        for (String p : a.split(";")) {
            if (!p.trim().isEmpty()) {
                parts.add(p.trim());
            }
        }
        List<String> list = new ArrayList<>();
        for (String p : e.split(",")) {
            if (!p.trim().isEmpty()) {
                list.add(p.trim());
            }
        }
        switch (op) {
            case "always":
                return true;
            case "equals":
                return a.equalsIgnoreCase(e) || containsIgnoreCase(parts, e);
            case "notEquals":
                return !(a.equalsIgnoreCase(e) || containsIgnoreCase(parts, e));
            case "contains":
                return a.toLowerCase(Locale.ROOT).contains(e.toLowerCase(Locale.ROOT));
            case "notContains":
                return !a.toLowerCase(Locale.ROOT).contains(e.toLowerCase(Locale.ROOT));
            case "in":
                return anyIn(parts, list);
            case "notIn":
                return !anyIn(parts, list);
            case "empty":
                return a.isEmpty();
            case "notEmpty":
                return !a.isEmpty();
            case "greaterThan":
            case "lessThan":
                try {
                    double x = Double.parseDouble(a.replace(",", ""));
                    double y = Double.parseDouble(e.replace(",", ""));
                    return "greaterThan".equals(op) ? x > y : x < y;
                } catch (NumberFormatException ex) {
                    return false;
                }
            default:
                return true;
        }
    }

    private static boolean containsIgnoreCase(List<String> list, String v) {
        for (String s : list) {
            if (s.equalsIgnoreCase(v)) {
                return true;
            }
        }
        return false;
    }

    private static boolean anyIn(List<String> parts, List<String> list) {
        for (String p : parts) {
            if (containsIgnoreCase(list, p)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ tokens

    private static final Pattern TOKEN = Pattern.compile("\\{([A-Za-z0-9_\\-.]+)\\}");

    static List<String> tokens(String template) {
        List<String> out = new ArrayList<>();
        if (template == null) {
            return out;
        }
        Matcher m = TOKEN.matcher(template);
        while (m.find()) {
            if (!out.contains(m.group(1))) {
                out.add(m.group(1));
            }
        }
        return out;
    }

    /**
     * Replaces {name} tokens in an HTML template. Values are HTML-escaped; when live is true each value is wrapped in
     * a span the browser can update. Tokens whose resolver returns null are left as they are.
     */
    static String fillTokens(String template, Function<String, String> resolver, boolean live) {
        if (template == null || template.indexOf('{') < 0) {
            return template == null ? "" : template;
        }
        Matcher m = TOKEN.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String v = resolver.apply(m.group(1));
            String rep;
            if (v == null) {
                rep = m.group(0);
            } else if (live) {
                rep = "<span class=\"cm-token\" data-cm-token=\"" + html(m.group(1)) + "\">" + html(v) + "</span>";
            } else {
                rep = html(v);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ------------------------------------------------------------------ site-wide banner

    /** Environment variable names read by the banner (UI HTML Injector). */
    static final String ENV_MESSAGE = "cm_banner_message";
    static final String ENV_TITLE = "cm_banner_title";
    static final String ENV_TYPE = "cm_banner_type";
    static final String ENV_STYLE = "cm_banner_style";
    static final String ENV_FROM = "cm_banner_from";
    static final String ENV_UNTIL = "cm_banner_until";
    static final String ENV_AUDIENCE = "cm_banner_audience";
    static final String ENV_DISMISSIBLE = "cm_banner_dismissible";

    private static final Pattern USERVIEW_PATH = Pattern.compile("^/web/(?:embed/)?userview/([A-Za-z0-9_\\-]+)(?:/.*)?$");

    /** The URL the browser asked for: the forward attribute when the request was forwarded, else the request URI. */
    static String originalUri(Object forwardUri, String requestUri) {
        return forwardUri instanceof String && !((String) forwardUri).isEmpty() ? (String) forwardUri : requestUri;
    }

    /** App id of a userview URL such as /jw/web/userview/crm/main/_/home; null for other pages. */
    static String appIdFromPath(String requestUri, String contextPath) {
        if (requestUri == null) {
            return null;
        }
        String path = requestUri;
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        int semi = path.indexOf(';');
        if (semi >= 0) {
            path = path.substring(0, semi);
        }
        Matcher m = USERVIEW_PATH.matcher(path);
        return m.matches() ? m.group(1) : null;
    }

    /**
     * Builds the banner from an app's environment variables, or returns null when there is nothing to show (no message,
     * outside the date window, or not in the audience). bodyHtml must already be safe HTML (the caller cleans it);
     * audienceCheck decides an audience list for the current user.
     */
    static Message banner(Map<String, String> env, String bodyHtml, String titleText, Date now,
            java.util.function.Predicate<String> audienceCheck) {
        if (env == null || blank(env.get(ENV_MESSAGE)) || blank(bodyHtml)) {
            return null;
        }
        if (!inWindow(env.get(ENV_FROM), env.get(ENV_UNTIL), now)) {
            return null;
        }
        String audience = env.get(ENV_AUDIENCE);
        if (!blank(audience) && (audienceCheck == null || !audienceCheck.test(audience))) {
            return null;
        }
        Message m = new Message();
        String type = typeOf(env.get(ENV_TYPE));
        m.type = type.isEmpty() || "custom".equals(type) ? "info" : type;
        m.style = oneOf(env.get(ENV_STYLE), new String[]{"banner", "toast", "solid", "soft"}, "banner");
        m.titleHtml = html(titleText == null ? "" : titleText.trim());
        m.bodyHtml = bodyHtml;
        m.dismissible = !"false".equalsIgnoreCase(str(env.get(ENV_DISMISSIBLE)).trim());
        m.rememberDismiss = true;
        m.domId = "cm-site-banner";
        m.extraClass = "cm-site-banner";
        m.key = key("banner", str(env.get(ENV_TITLE)), str(env.get(ENV_MESSAGE)));
        return m;
    }

    // ------------------------------------------------------------------ rendering

    static String render(Message m) {
        String type = oneOf(m.type, TYPES, "info");
        String style = oneOf(m.style, STYLES, "soft");
        String[] p = palette(type);
        String accent = p[0], bg = p[1], fg = p[2];
        if ("custom".equals(type)) {
            accent = orElse(color(m.accent), "#7c3aed");
            bg = orElse(color(m.background), "#f5f3ff");
            fg = orElse(color(m.textColor), "#2e1065");
        }
        String icon = blank(m.icon) ? defaultIcon(type) : "none".equalsIgnoreCase(m.icon.trim()) ? "" : cssClasses(m.icon);
        boolean urgent = "danger".equals(type) || "warning".equals(type);

        StringBuilder h = new StringBuilder(512);
        h.append("<div");
        if (!blank(m.domId)) {
            h.append(" id=\"").append(html(m.domId)).append('"');
        }
        h.append(" class=\"cm-msg cm-").append(type).append(" cm-").append(style);
        if (!blank(m.extraClass)) {
            h.append(' ').append(cssClasses(m.extraClass));
        }
        if ("toast".equals(style)) {
            h.append(" cm-pos-").append(oneOf(m.position,
                    new String[]{"top-right", "top-left", "top-center", "bottom-right", "bottom-left", "bottom-center"},
                    "top-right"));
        }
        h.append("\" role=\"").append(urgent ? "alert" : "status").append('"');
        h.append(" style=\"--cm-c:").append(accent).append(";--cm-bg:").append(bg).append(";--cm-fg:").append(fg);
        if (m.hidden) {
            h.append(";display:none");
        }
        h.append('"');
        if (m.dismissible && m.rememberDismiss && !blank(m.key)) {
            h.append(" data-cm-key=\"").append(html(m.key)).append('"');
        }
        if (m.autoHideSeconds > 0) {
            h.append(" data-cm-autohide=\"").append(m.autoHideSeconds).append('"');
        }
        h.append('>');
        if (!icon.isEmpty()) {
            h.append("<span class=\"cm-ico\"><i class=\"").append(icon).append("\" aria-hidden=\"true\"></i></span>");
        }
        h.append("<div class=\"cm-body\">");
        if (!blank(m.titleHtml)) {
            h.append("<div class=\"cm-title\">").append(m.titleHtml).append("</div>");
        }
        if (!blank(m.bodyHtml)) {
            h.append("<div class=\"cm-text\">").append(m.bodyHtml).append("</div>");
        }
        h.append("</div>");
        if (m.dismissible) {
            h.append("<button type=\"button\" class=\"cm-close\" aria-label=\"Dismiss\" title=\"Dismiss\">&times;</button>");
        }
        h.append("</div>");
        return h.toString();
    }

    private static String orElse(String a, String b) {
        return blank(a) ? b : a;
    }

    /** Small pill/dot/alert used in datalist cells. */
    static String cell(String type, String style, String labelHtml, String icon, String accent, String background,
            String textColor) {
        String t = oneOf(type, TYPES, "neutral");
        String[] p = palette(t);
        String c = p[0], bg = p[1], fg = p[2];
        if ("custom".equals(t)) {
            c = orElse(color(accent), "#7c3aed");
            bg = orElse(color(background), "#f5f3ff");
            fg = orElse(color(textColor), "#2e1065");
        }
        String ic = cssClasses(icon);
        String st = oneOf(style, new String[]{"pill", "solid", "dot", "text", "alert"}, "pill");
        StringBuilder h = new StringBuilder("<span class=\"cm-cell cm-cell-").append(st).append(" cm-").append(t)
                .append("\" style=\"");
        switch (st) {
            case "solid":
                h.append("display:inline-flex;align-items:center;gap:5px;padding:2px 10px;border-radius:999px;font-size:12px;font-weight:600;line-height:1.6;white-space:nowrap;background:")
                 .append(c).append(";color:#fff");
                break;
            case "dot":
                h.append("display:inline-flex;align-items:center;gap:6px;white-space:nowrap;color:").append(fg);
                break;
            case "text":
                h.append("display:inline-flex;align-items:center;gap:5px;font-weight:600;color:").append(c);
                break;
            case "alert":
                h.append("display:flex;align-items:flex-start;gap:8px;padding:6px 10px;border-radius:6px;border-left:3px solid ")
                 .append(c).append(";background:").append(bg).append(";color:").append(fg).append(";font-size:13px");
                break;
            default:
                h.append("display:inline-flex;align-items:center;gap:5px;padding:2px 10px;border-radius:999px;font-size:12px;font-weight:600;line-height:1.6;white-space:nowrap;background:")
                 .append(bg).append(";color:").append(fg).append(";box-shadow:inset 0 0 0 1px ").append(c).append("33");
        }
        h.append("\">");
        if ("dot".equals(st)) {
            h.append("<span aria-hidden=\"true\" style=\"width:8px;height:8px;border-radius:50%;flex:0 0 8px;background:")
             .append(c).append("\"></span>");
        } else if (!ic.isEmpty()) {
            h.append("<i class=\"").append(ic).append("\" aria-hidden=\"true\"");
            if ("alert".equals(st)) {
                h.append(" style=\"color:").append(c).append(";margin-top:2px\"");
            }
            h.append("></i>");
        }
        h.append("<span>").append(labelHtml).append("</span></span>");
        return h.toString();
    }

    /** Styles and behaviour shared by every message; emitted once per page (guarded by id). */
    static String assets() {
        return "<style id=\"cm-css\">" + CSS + "</style><script>" + JS + "</script>";
    }

    static final String CSS = ""
        + ".cm-msg{--cm-c:#2563eb;--cm-bg:#eff6ff;--cm-fg:#1e3a8a;position:relative;display:flex;gap:12px;align-items:flex-start;"
        + "box-sizing:border-box;width:100%;padding:14px 16px;margin:0 0 12px;border-radius:10px;font-size:14px;line-height:1.5;"
        + "color:var(--cm-fg);background:var(--cm-bg);border:1px solid color-mix(in srgb,var(--cm-c) 22%,transparent);"
        + "border-left:4px solid var(--cm-c);transition:opacity .25s ease,transform .25s ease,max-height .3s ease;}"
        + ".cm-msg .cm-ico{flex:0 0 auto;font-size:18px;line-height:1.3;color:var(--cm-c)}"
        + ".cm-msg .cm-body{flex:1 1 auto;min-width:0;overflow-wrap:anywhere}"
        + ".cm-msg .cm-title{font-weight:700;margin:0 0 2px;font-size:15px}"
        + ".cm-msg .cm-text>:first-child{margin-top:0}.cm-msg .cm-text>:last-child{margin-bottom:0}"
        + ".cm-msg .cm-text a{color:inherit;text-decoration:underline;font-weight:600}"
        + ".cm-msg .cm-close{flex:0 0 auto;margin:-4px -6px 0 4px;padding:0 6px;border:0;background:transparent;color:inherit;"
        + "opacity:.55;font-size:22px;line-height:1;cursor:pointer;border-radius:6px;height:auto;min-height:0;box-shadow:none}"
        + ".cm-msg .cm-close:hover,.cm-msg .cm-close:focus{opacity:1;background:color-mix(in srgb,var(--cm-c) 14%,transparent);outline:none}"
        + ".cm-msg.cm-outline{background:#fff;border:1px solid var(--cm-c);border-left-width:4px}"
        + ".cm-msg.cm-minimal{background:transparent;border:0;padding:6px 0;}"
        + ".cm-msg.cm-solid,.cm-msg.cm-banner,.cm-msg.cm-toast{background:var(--cm-c);color:#fff;border-color:var(--cm-c)}"
        + ".cm-msg.cm-solid .cm-ico,.cm-msg.cm-banner .cm-ico,.cm-msg.cm-toast .cm-ico{color:#fff}"
        + ".cm-msg.cm-banner{border-radius:0;border:0;justify-content:center;text-align:left;padding:12px 20px;align-items:center}"
        + ".cm-msg.cm-banner .cm-body{flex:0 1 auto}.cm-msg.cm-banner .cm-title{display:inline;margin-right:6px}"
        + ".cm-msg.cm-banner .cm-text{display:inline}.cm-msg.cm-banner .cm-close{margin-left:16px;margin-top:0}"
        + ".cm-msg.cm-toast{position:fixed;z-index:10050;width:360px;max-width:calc(100vw - 32px);border:0;"
        + "box-shadow:0 12px 32px rgba(15,23,42,.22),0 2px 6px rgba(15,23,42,.12);animation:cm-in .3s ease}"
        + ".cm-pos-top-right{top:76px;right:16px}.cm-pos-top-left{top:76px;left:16px}"
        + ".cm-pos-top-center{top:76px;left:50%;margin-left:-180px}"
        + ".cm-pos-bottom-right{bottom:16px;right:16px}.cm-pos-bottom-left{bottom:16px;left:16px}"
        + ".cm-pos-bottom-center{bottom:16px;left:50%;margin-left:-180px}"
        + "@media (max-width:480px){.cm-msg.cm-toast{left:16px;right:16px;margin-left:0;width:auto}}"
        + ".cm-msg.cm-gone{opacity:0;transform:translateY(-6px)}"
        + "@keyframes cm-in{from{opacity:0;transform:translateY(-8px)}to{opacity:1;transform:none}}"
        + "@media (prefers-reduced-motion:reduce){.cm-msg{transition:none}.cm-msg.cm-toast{animation:none}}"
        + ".cm-page .cm-page-title{font-size:1.4rem;margin:0 0 4px}.cm-page .cm-page-intro{color:#6b7280;margin:0 0 18px}"
        + ".cm-page .cm-grid{display:grid;gap:14px;grid-template-columns:repeat(var(--cm-cols,2),minmax(0,1fr))}"
        + ".cm-page .cm-grid .cm-msg{margin:0;height:100%}"
        + "@media (max-width:768px){.cm-page .cm-grid{grid-template-columns:1fr}}"
        + ".cm-page .cm-meta{display:block;margin-top:6px;font-size:12px;opacity:.7}"
        + ".cm-page .cm-empty{display:flex;flex-direction:column;align-items:center;gap:8px;padding:48px 16px;color:#6b7280;"
        + "border:1px dashed #d1d5db;border-radius:12px;text-align:center}.cm-page .cm-empty i{font-size:28px;opacity:.6}"
        + ".cm-field{margin-bottom:4px}.cm-field .cm-msg{margin-bottom:0}"
        + ".cm-msg.cm-site-banner{margin:0;position:relative;z-index:1030}"
        + ".cm-msg.cm-site-banner.cm-soft,.cm-msg.cm-site-banner.cm-solid{border-radius:0;border-left:0;border-right:0;border-top:0}";

    /** Lowers menu count badges by the messages this browser has closed ("remember when closed"). */
    static final String COUNT_JS = "<script>(function(){var s;try{s=window.localStorage;}catch(e){}if(!s)return;"
        + "var b=document.querySelectorAll('.cm-count[data-cm-keys]');for(var i=0;i<b.length;i++){"
        + "var k=b[i].getAttribute('data-cm-keys').split(' '),n=parseInt(b[i].getAttribute('data-cm-total'),10)||0;"
        + "for(var j=0;j<k.length;j++){if(k[j]&&s.getItem('cm:'+k[j]))n--;}"
        + "b[i].textContent=n;b[i].style.display=n>0?'':'none';}})();</script>";

    static final String JS = ""
        + "(function(){if(window.CustomMessage)return;"
        + "function store(){try{return window.localStorage;}catch(e){return null;}}"
        + "function hide(el,remember){if(!el||el.getAttribute('data-cm-closed'))return;el.setAttribute('data-cm-closed','1');"
        + "var k=el.getAttribute('data-cm-key'),s=store();if(remember&&k&&s){try{s.setItem('cm:'+k,'1');}catch(e){}}"
        + "el.classList.add('cm-gone');setTimeout(function(){el.style.display='none';},260);}"
        + "function init(root){var s=store();var list=(root||document).querySelectorAll('.cm-msg:not([data-cm-ready])');"
        + "for(var i=0;i<list.length;i++){var el=list[i];el.setAttribute('data-cm-ready','1');"
        + "var k=el.getAttribute('data-cm-key');if(k&&s&&s.getItem('cm:'+k)){el.style.display='none';el.setAttribute('data-cm-closed','1');continue;}"
        + "var t=parseInt(el.getAttribute('data-cm-autohide'),10);if(t>0){(function(x){setTimeout(function(){hide(x,false);},t*1000);})(el);}}"
        + "stack();}"
        + "function stack(){var pos={};var list=document.querySelectorAll('.cm-msg.cm-toast');"
        + "for(var i=0;i<list.length;i++){var el=list[i];if(el.style.display==='none')continue;"
        + "var m=/cm-pos-([a-z\\-]+)/.exec(el.className);var p=m?m[1]:'top-right';var off=pos[p]||0;"
        + "if(off){if(p.indexOf('top')===0)el.style.marginTop=off+'px';else el.style.marginBottom=off+'px';}"
        + "pos[p]=off+el.offsetHeight+10;}}"
        + "document.addEventListener('click',function(e){var b=e.target&&e.target.closest?e.target.closest('.cm-close'):null;"
        + "if(!b)return;e.preventDefault();var el=b.closest('.cm-msg');hide(el,true);setTimeout(function(){stack();counts();},300);});"
        + "function counts(){var s=store();if(!s)return;var b=document.querySelectorAll('.cm-count[data-cm-keys]');for(var i=0;i<b.length;i++){"
        + "var k=b[i].getAttribute('data-cm-keys').split(' '),n=parseInt(b[i].getAttribute('data-cm-total'),10)||0;"
        + "for(var j=0;j<k.length;j++){if(k[j]&&s.getItem('cm:'+k[j]))n--;}b[i].textContent=n;b[i].style.display=n>0?'':'none';}}"
        + "document.addEventListener('keydown',function(e){if(e.key==='Escape'){var t=document.querySelectorAll('.cm-msg.cm-toast');"
        + "for(var i=0;i<t.length;i++){if(t[i].querySelector('.cm-close'))hide(t[i],true);}}});"
        + "window.CustomMessage={init:init,hide:hide,stack:stack};"
        + "if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',function(){init();});}})();"
        + "window.CustomMessage&&window.CustomMessage.init();";
}
