package com.mokxa.joget.custommessage;

import org.joget.apps.app.model.AppDefinition;
import org.joget.apps.app.service.AppUtil;
import org.joget.commons.util.LogUtil;
import org.joget.commons.util.StringUtil;
import org.joget.directory.model.Group;
import org.joget.directory.model.service.DirectoryManager;
import org.joget.workflow.util.WorkflowUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Helpers that need the Joget runtime. */
final class Runtime {

    private Runtime() {
    }

    /** Processes hash variables in plain text; the caller escapes the result. */
    static String text(String template) {
        if (template == null) {
            return "";
        }
        if (template.indexOf('#') < 0) {
            return template;
        }
        return AppUtil.processHashVariable(template, null, null, null);
    }

    /**
     * Turns a rich-text template into safe HTML: hash variable values are HTML-escaped, then the whole result is
     * cleaned with Joget's relaxed whitelist (no scripts, event handlers or javascript: links).
     */
    static String richHtml(String template) {
        if (template == null || template.trim().isEmpty()) {
            return "";
        }
        String s = template.indexOf('#') < 0 ? template
                : AppUtil.processHashVariable(template, null, StringUtil.TYPE_HTML, null);
        String clean = StringUtil.stripHtmlRelaxed(s);
        return clean == null ? "" : clean.trim();
    }

    /** Plain text with hash variables of the given app processed. */
    static String text(String template, AppDefinition appDef) {
        if (template == null) {
            return "";
        }
        if (template.indexOf('#') < 0) {
            return template;
        }
        return AppUtil.processHashVariable(template, null, null, null, appDef);
    }

    /** As {@link #richHtml(String)}, for a given app (used outside a userview request context). */
    static String richHtml(String template, AppDefinition appDef) {
        if (template == null || template.trim().isEmpty()) {
            return "";
        }
        String s = template.indexOf('#') < 0 ? template
                : AppUtil.processHashVariable(template, null, StringUtil.TYPE_HTML, null, appDef);
        String clean = StringUtil.stripHtmlRelaxed(s);
        return clean == null ? "" : clean.trim();
    }

    /** Cleans HTML that came from data (no hash variables processed). */
    static String cleanHtml(String html) {
        if (html == null || html.trim().isEmpty()) {
            return "";
        }
        String clean = StringUtil.stripHtmlRelaxed(html);
        return clean == null ? "" : clean.trim();
    }

    static String username() {
        String u = WorkflowUtil.getCurrentUsername();
        return u == null ? "" : u;
    }

    static boolean anonymous() {
        return WorkflowUtil.isCurrentUserAnonymous();
    }

    static List<String> groupIds() {
        List<String> ids = new ArrayList<>();
        if (anonymous()) {
            return ids;
        }
        try {
            DirectoryManager dm = (DirectoryManager) AppUtil.getApplicationContext().getBean("directoryManager");
            Collection<Group> groups = dm.getGroupByUsername(username());
            if (groups != null) {
                for (Group g : groups) {
                    ids.add(g.getId());
                }
            }
        } catch (Exception e) {
            LogUtil.warn(Runtime.class.getName(), "Cannot read the groups of the current user: " + e.getMessage());
        }
        return ids;
    }

    static boolean inAudience(String audience) {
        if (MessageUtil.blank(audience)) {
            return true;
        }
        return MessageUtil.inAudience(audience, username(), anonymous(), groupIds());
    }

    /**
     * CSS + script. Emitted with every rendering (the script installs itself once), so the styles are present even
     * when Joget renders an element more than once or loads it by AJAX.
     */
    static String assets() {
        return MessageUtil.assets();
    }

    static String appId() {
        try {
            return AppUtil.getCurrentAppDefinition() == null ? "" : AppUtil.getCurrentAppDefinition().getAppId();
        } catch (Exception e) {
            return "";
        }
    }
}
