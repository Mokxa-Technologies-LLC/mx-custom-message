package com.mokxa.joget.custommessage;

import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.datalist.model.DataList;
import org.joget.apps.datalist.model.DataListColumn;
import org.joget.apps.datalist.model.DataListColumnFormatDefault;

import java.util.Map;

/**
 * Datalist formatter that shows a column value as a coloured message: a pill, a solid pill, a status dot, coloured
 * text or a small alert box. Values are mapped to a type (info, success, warning, danger, neutral, custom) by a
 * mapping table, and optionally by common words such as "approved", "pending" or "rejected".
 */
public class CustomMessageFormatter extends DataListColumnFormatDefault {

    @Override
    public String getName() {
        return "Custom Message Formatter";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("custommessage.formatter.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("custommessage.formatter.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomMessageFormatter.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String format(DataList dataList, DataListColumn column, Object row, Object value) {
        String raw = value == null ? "" : value.toString().trim();
        if (raw.isEmpty()) {
            if ("true".equals(getPropertyString("hideEmpty"))) {
                return "";
            }
            String emptyText = getPropertyString("emptyText");
            if (MessageUtil.blank(emptyText)) {
                return "";
            }
            raw = "";
        }

        String type = "";
        String label = null;
        String icon = "";
        Object grid = getProperty("mappings");
        if (grid instanceof Object[]) {
            for (Object o : (Object[]) grid) {
                if (!(o instanceof Map)) {
                    continue;
                }
                Map<?, ?> m = (Map<?, ?>) o;
                String v = MessageUtil.str(m.get("value")).trim();
                if (matches(v, raw)) {
                    type = MessageUtil.oneOf(MessageUtil.str(m.get("type")), MessageUtil.TYPES, "info");
                    String l = MessageUtil.str(m.get("label"));
                    label = l.trim().isEmpty() ? null : l;
                    icon = MessageUtil.str(m.get("icon"));
                    break;
                }
            }
        }
        if (type.isEmpty() && !"false".equals(getPropertyString("autoMap"))) {
            type = MessageUtil.typeOf(raw);
        }
        if (type.isEmpty()) {
            type = MessageUtil.oneOf(getPropertyString("defaultType"), MessageUtil.TYPES, "neutral");
        }
        if (icon.trim().isEmpty() && "true".equals(getPropertyString("showIcon"))) {
            icon = MessageUtil.defaultIcon(type);
        }

        String text;
        if (label != null) {
            text = label;
        } else if (raw.isEmpty()) {
            text = getPropertyString("emptyText");
        } else {
            text = raw.replaceAll("<[^>]*>", "").trim();
        }
        if ("upper".equals(getPropertyString("textCase"))) {
            text = text.toUpperCase();
        } else if ("title".equals(getPropertyString("textCase"))) {
            text = titleCase(text);
        }
        String tooltip = getPropertyString("tooltip");
        String cell = MessageUtil.cell(type, getPropertyString("style"), MessageUtil.html(text), icon,
                getPropertyString("accentColor"), getPropertyString("backgroundColor"), getPropertyString("textColor"));
        if (!MessageUtil.blank(tooltip)) {
            cell = "<span title=\"" + MessageUtil.html(tooltip.replace("{value}", raw)) + "\">" + cell + "</span>";
        }
        return cell;
    }

    /** "*" matches anything, otherwise a comma list of values compared without case. */
    private static boolean matches(String spec, String value) {
        if (spec.isEmpty()) {
            return false;
        }
        if ("*".equals(spec)) {
            return true;
        }
        for (String s : spec.split(",")) {
            if (s.trim().equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private static String titleCase(String s) {
        StringBuilder b = new StringBuilder(s.length());
        boolean up = true;
        for (char c : s.toLowerCase().toCharArray()) {
            if (Character.isLetter(c)) {
                b.append(up ? Character.toUpperCase(c) : c);
                up = false;
            } else {
                b.append(c);
                up = c == ' ' || c == '-' || c == '_' || c == '/';
            }
        }
        return b.toString();
    }
}
