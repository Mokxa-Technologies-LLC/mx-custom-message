package com.mokxa.joget.custommessage;

import org.joget.apps.app.model.AppDefinition;
import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppService;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.form.dao.FormDataDao;
import org.joget.apps.form.model.FormRow;
import org.joget.apps.form.model.FormRowSet;
import org.joget.apps.userview.model.UserviewMenu;
import org.joget.commons.util.LogUtil;
import org.joget.commons.util.StringUtil;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Userview menu that shows a page of messages (announcements, notices, alerts). The messages are typed in the menu
 * settings, or read from the records of a form (an "Announcements" CRUD that business users maintain), filtered by an
 * active flag, a start/end date and an audience of users and groups. The menu label can show how many messages are
 * current.
 */
public class CustomMessageMenu extends UserviewMenu {

    private List<Message> cache;

    @Override
    public String getName() {
        return "Custom Message Menu";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("custommessage.menu.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("custommessage.menu.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomMessageMenu.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String getCategory() {
        return "Custom";
    }

    @Override
    public String getIcon() {
        return "<i class=\"fas fa-bullhorn\"></i>";
    }

    @Override
    public boolean isHomePageSupported() {
        return true;
    }

    // ------------------------------------------------------------------ menu

    @Override
    public String getDecoratedMenu() {
        if (!"true".equals(getPropertyString("showCount"))) {
            return null;
        }
        List<Message> list = messages();
        StringBuilder keys = new StringBuilder();
        for (Message m : list) {
            if (m.dismissible && m.rememberDismiss && !MessageUtil.blank(m.key)) {
                keys.append(keys.length() == 0 ? "" : " ").append(m.key);
            }
        }
        String label = getPropertyString("label");
        label = label == null ? "" : StringUtil.stripHtmlRelaxed(label);
        StringBuilder a = new StringBuilder("<a href=\"").append(MessageUtil.html(getUrl()))
                .append("\" class=\"menu-link default\"><span>").append(label).append("</span>");
        if (!list.isEmpty()) {
            a.append(" <span class=\"pull-right badge rowCount cm-count\" data-cm-total=\"").append(list.size())
             .append("\" data-cm-keys=\"").append(MessageUtil.html(keys.toString())).append("\">")
             .append(list.size()).append("</span>");
        }
        a.append("</a>");
        if (keys.length() > 0) {
            a.append(MessageUtil.COUNT_JS);
        }
        return a.toString();
    }

    @Override
    public String getRenderPage() {
        List<Message> list = messages();
        int columns = Math.max(1, Math.min(MessageUtil.parseInt(getPropertyString("columns"), 2), 4));
        boolean grid = "grid".equals(getPropertyString("layout"));

        StringBuilder h = new StringBuilder();
        h.append(Runtime.assets());
        h.append("<div class=\"cm-page\">");
        String title = getPropertyString("pageTitle");
        if (!MessageUtil.blank(title)) {
            h.append("<h2 class=\"cm-page-title\">").append(MessageUtil.html(Runtime.text(title))).append("</h2>");
        }
        String intro = getPropertyString("intro");
        if (!MessageUtil.blank(intro)) {
            h.append("<p class=\"cm-page-intro\">").append(MessageUtil.html(Runtime.text(intro))).append("</p>");
        }
        if (list.isEmpty()) {
            String empty = getPropertyString("emptyText");
            if (MessageUtil.blank(empty)) {
                empty = AppPluginUtil.getMessage("custommessage.menu.empty", getClassName(), Activator.MESSAGES);
            }
            h.append("<div class=\"cm-empty\"><i class=\"far fa-bell-slash\" aria-hidden=\"true\"></i><span>")
             .append(MessageUtil.html(Runtime.text(empty))).append("</span></div>");
        } else {
            h.append("<div class=\"").append(grid ? "cm-grid\" style=\"--cm-cols:" + columns : "cm-stack").append("\">");
            for (Message m : list) {
                h.append(MessageUtil.render(m));
            }
            h.append("</div>");
        }
        h.append("</div>");
        return h.toString();
    }

    // ------------------------------------------------------------------ messages

    private List<Message> messages() {
        if (cache == null) {
            cache = "table".equals(getPropertyString("source")) ? fromTable() : fromSettings();
        }
        return cache;
    }

    private Message base() {
        Message m = new Message();
        m.style = getPropertyString("style");
        m.dismissible = "true".equals(getPropertyString("dismissible"));
        m.rememberDismiss = "true".equals(getPropertyString("rememberDismiss"));
        m.autoHideSeconds = MessageUtil.parseInt(getPropertyString("autoHide"), 0);
        m.position = getPropertyString("position");
        m.extraClass = getPropertyString("cssClass");
        return m;
    }

    private List<Message> fromSettings() {
        List<Message> out = new ArrayList<>();
        Object grid = getProperty("messages");
        if (!(grid instanceof Object[])) {
            return out;
        }
        Date now = new Date();
        int i = 0;
        for (Object o : (Object[]) grid) {
            i++;
            if (!(o instanceof Map)) {
                continue;
            }
            Map<?, ?> row = (Map<?, ?>) o;
            String from = Runtime.text(MessageUtil.str(row.get("showFrom")));
            String to = Runtime.text(MessageUtil.str(row.get("showTo")));
            if (!MessageUtil.inWindow(from, to, now) || !Runtime.inAudience(Runtime.text(MessageUtil.str(row.get("audience"))))) {
                continue;
            }
            String title = MessageUtil.html(Runtime.text(MessageUtil.str(row.get("title"))));
            String body = Runtime.richHtml(MessageUtil.str(row.get("message")).replace("\r\n", "\n").replace("\n", "<br>"));
            if (title.isEmpty() && body.isEmpty()) {
                continue;
            }
            Message m = base();
            String type = MessageUtil.typeOf(MessageUtil.str(row.get("type")));
            m.type = type.isEmpty() ? "info" : type;
            m.icon = MessageUtil.str(row.get("icon"));
            m.titleHtml = title;
            m.bodyHtml = body;
            m.accent = getPropertyString("accentColor");
            m.background = getPropertyString("backgroundColor");
            m.textColor = getPropertyString("textColor");
            m.key = MessageUtil.key(Runtime.appId(), getPropertyString("customId"), String.valueOf(i), title, body);
            out.add(m);
        }
        return out;
    }

    private List<Message> fromTable() {
        List<Message> out = new ArrayList<>();
        String formDefId = getPropertyString("formDefId");
        if (MessageUtil.blank(formDefId)) {
            return out;
        }
        try {
            AppDefinition appDef = AppUtil.getCurrentAppDefinition();
            AppService appService = (AppService) AppUtil.getApplicationContext().getBean("appService");
            FormDataDao dao = (FormDataDao) AppUtil.getApplicationContext().getBean("formDataDao");
            String table = appService.getFormTableName(appDef, formDefId);
            if (MessageUtil.blank(table)) {
                return out;
            }
            String sort = getPropertyString("sortField");
            if (MessageUtil.blank(sort)) {
                sort = "dateCreated";
            }
            boolean desc = !"asc".equals(getPropertyString("sortOrder"));
            int max = Math.max(1, Math.min(MessageUtil.parseInt(getPropertyString("maxItems"), 20), 200));
            FormRowSet rows = dao.find(formDefId, table, null, null, sort, desc, 0, 1000);
            if (rows == null) {
                return out;
            }
            String titleF = getPropertyString("titleField");
            String msgF = getPropertyString("messageField");
            String typeF = getPropertyString("typeField");
            String iconF = getPropertyString("iconField");
            String fromF = getPropertyString("startField");
            String toF = getPropertyString("endField");
            String audF = getPropertyString("audienceField");
            String actF = getPropertyString("activeField");
            String actV = Runtime.text(getPropertyString("activeValue"));
            boolean allowHtml = "true".equals(getPropertyString("allowHtml"));
            boolean showDate = "true".equals(getPropertyString("showDate"));
            String fixedType = MessageUtil.typeOf(getPropertyString("defaultType"));
            Date now = new Date();
            DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM, localeOf());

            for (FormRow r : rows) {
                if (!MessageUtil.blank(actF)) {
                    String want = MessageUtil.blank(actV) ? "true,yes,y,1,active,on" : actV;
                    if (!MessageUtil.test("in", col(r, actF), want)) {
                        continue;
                    }
                }
                if (!MessageUtil.inWindow(col(r, fromF), col(r, toF), now)) {
                    continue;
                }
                if (!Runtime.inAudience(col(r, audF))) {
                    continue;
                }
                String title = MessageUtil.html(col(r, titleF));
                String raw = col(r, msgF);
                String body = allowHtml ? Runtime.cleanHtml(raw) : MessageUtil.textToHtml(raw);
                if (title.isEmpty() && body.isEmpty()) {
                    continue;
                }
                if (showDate && r.getDateCreated() != null) {
                    body += "<span class=\"cm-meta\">" + MessageUtil.html(df.format(r.getDateCreated())) + "</span>";
                }
                Message m = base();
                String type = MessageUtil.typeOf(col(r, typeF));
                m.type = !type.isEmpty() ? type : (fixedType.isEmpty() ? "info" : fixedType);
                m.icon = col(r, iconF);
                m.titleHtml = title;
                m.bodyHtml = body;
                m.accent = getPropertyString("accentColor");
                m.background = getPropertyString("backgroundColor");
                m.textColor = getPropertyString("textColor");
                m.key = MessageUtil.key(Runtime.appId(), formDefId, r.getId(), title, body);
                out.add(m);
                if (out.size() >= max) {
                    break;
                }
            }
        } catch (Exception e) {
            LogUtil.error(getClassName(), e, "Cannot load messages from form " + formDefId);
        }
        return out;
    }

    private static String col(FormRow r, String field) {
        if (MessageUtil.blank(field)) {
            return "";
        }
        String v = r.getProperty(field.trim());
        return v == null ? "" : v.trim();
    }

    private static Locale localeOf() {
        try {
            return org.springframework.context.i18n.LocaleContextHolder.getLocale();
        } catch (Throwable t) {
            return Locale.getDefault();
        }
    }
}
