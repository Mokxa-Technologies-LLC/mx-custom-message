package com.mokxa.joget.custommessage;

import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppUtil;
import org.joget.apps.form.model.Element;
import org.joget.apps.form.model.Form;
import org.joget.apps.form.model.FormBuilderPaletteElement;
import org.joget.apps.form.model.FormData;
import org.joget.apps.form.model.FormRowSet;
import org.joget.apps.form.service.FormUtil;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Form element that shows a message box: info, success, warning, danger, neutral or custom colours, as a soft
 * callout, outline, solid box, banner, floating toast or minimal line. The title and message accept hash variables and
 * {fieldId} tokens (values of other fields, updated while the user types). The message can be shown only when another
 * field matches a condition (re-checked in the browser), only in a date window, only to some users or groups, and only
 * when adding, editing or viewing a record. It stores nothing.
 */
public class CustomMessageField extends Element implements FormBuilderPaletteElement {

    @Override
    public String getName() {
        return "Custom Message";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("custommessage.field.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getLabel() {
        return AppPluginUtil.getMessage("custommessage.field.label", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public String getPropertyOptions() {
        return AppUtil.readPluginResource(getClassName(), "/properties/CustomMessageField.json", null, true, Activator.MESSAGES);
    }

    @Override
    public String getFormBuilderCategory() {
        return "Custom";
    }

    @Override
    public int getFormBuilderPosition() {
        return 920;
    }

    @Override
    public String getFormBuilderIcon() {
        return "<i class=\"fas fa-comment-alt\"></i>";
    }

    @Override
    public String getFormBuilderTemplate() {
        return "<div style='display:flex;gap:10px;padding:12px 14px;border-radius:8px;background:#eff6ff;color:#1e3a8a;"
                + "border-left:4px solid #2563eb'><i class='fas fa-info-circle' style='color:#2563eb;margin-top:3px'></i>"
                + "<div><b>Custom Message</b><br>Your message here</div></div>";
    }

    @Override
    public String getDefaultPropertyValues() {
        return "{\"label\":\"Message\",\"type\":\"info\",\"style\":\"soft\",\"title\":\"Please note\","
                + "\"message\":\"Your message here.\",\"liveUpdate\":\"true\",\"displayMode\":\"all\","
                + "\"operator\":\"always\",\"position\":\"top-right\"}";
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public String renderTemplate(FormData formData, Map dataModel) {
        boolean builder = FormUtil.isFormBuilderActive();
        boolean readonly = FormUtil.isReadonly(this, formData);
        String html = "";
        Map<String, String> watch = new LinkedHashMap<>();
        String condParam = "";

        if (builder || isShown(formData, readonly)) {
            Form root = FormUtil.findRootForm(this);
            Function<String, String> resolver = fieldResolver(root, formData);
            boolean live = !readonly && !builder && "true".equals(getPropertyString("liveUpdate"));

            String titleTpl = MessageUtil.html(Runtime.text(getPropertyString("title")));
            String bodyTpl = Runtime.richHtml(getPropertyString("message"));

            Message m = new Message();
            m.type = getPropertyString("type");
            m.style = getPropertyString("style");
            if (builder && "toast".equals(m.style)) {
                m.style = "solid";   // keep the preview inside the canvas
            }
            m.titleHtml = MessageUtil.fillTokens(titleTpl, resolver, live);
            m.bodyHtml = MessageUtil.fillTokens(bodyTpl, resolver, live);
            m.icon = getPropertyString("icon");
            m.dismissible = "true".equals(getPropertyString("dismissible")) && !builder;
            m.rememberDismiss = "true".equals(getPropertyString("rememberDismiss"));
            m.autoHideSeconds = builder ? 0 : MessageUtil.parseInt(getPropertyString("autoHide"), 0);
            m.accent = getPropertyString("accentColor");
            m.background = getPropertyString("backgroundColor");
            m.textColor = getPropertyString("textColor");
            m.position = getPropertyString("position");
            m.extraClass = getPropertyString("cssClass");
            m.key = MessageUtil.key(Runtime.appId(), getPropertyString(FormUtil.PROPERTY_ID), titleTpl, bodyTpl);

            String fieldId = getPropertyString("conditionField");
            String op = MessageUtil.oneOf(getPropertyString("operator"), MessageUtil.OPERATORS, "always");
            if (!builder && !"always".equals(op) && !MessageUtil.blank(fieldId)) {
                String actual = resolver.apply(fieldId.trim());
                boolean ok = MessageUtil.test(op, actual, Runtime.text(getPropertyString("compareValue")));
                m.hidden = !ok;
                if (live) {
                    Element el = root == null ? null : FormUtil.findElement(fieldId.trim(), root, formData);
                    if (el != null) {
                        condParam = FormUtil.getElementParameterName(el);
                    }
                }
            }

            if (live) {
                for (String id : MessageUtil.tokens(titleTpl + " " + bodyTpl)) {
                    Element el = root == null ? null : FormUtil.findElement(id, root, formData);
                    if (el != null) {
                        watch.put(id, FormUtil.getElementParameterName(el));
                    }
                }
            }
            // Hidden by the condition and nothing in the browser can show it again: render nothing.
            if (!(m.hidden && condParam.isEmpty())) {
                html = MessageUtil.render(m);
            }
        }

        dataModel.put("messageHtml", html);
        dataModel.put("assetsHtml", html.isEmpty() ? "" : Runtime.assets());
        dataModel.put("watch", watch);
        dataModel.put("condParam", condParam);
        dataModel.put("condOperator", MessageUtil.oneOf(getPropertyString("operator"), MessageUtil.OPERATORS, "always"));
        dataModel.put("condValue", condParam.isEmpty() ? "" : Runtime.text(getPropertyString("compareValue")));
        dataModel.put("builder", builder);
        return FormUtil.generateElementHtml(this, formData, "customMessageField.ftl", dataModel);
    }

    /** Display mode, date window and audience. */
    private boolean isShown(FormData formData, boolean readonly) {
        String mode = getPropertyString("displayMode");
        boolean isNew = formData == null || MessageUtil.blank(formData.getPrimaryKeyValue());
        if ("add".equals(mode) && (!isNew || readonly)) {
            return false;
        }
        if ("edit".equals(mode) && (isNew || readonly)) {
            return false;
        }
        if ("view".equals(mode) && !readonly) {
            return false;
        }
        if ("editable".equals(mode) && readonly) {
            return false;
        }
        if (!MessageUtil.inWindow(Runtime.text(getPropertyString("showFrom")), Runtime.text(getPropertyString("showTo")), new Date())) {
            return false;
        }
        return Runtime.inAudience(Runtime.text(getPropertyString("audience")));
    }

    private Function<String, String> fieldResolver(Form root, FormData formData) {
        return id -> {
            Element el = root == null ? null : FormUtil.findElement(id, root, formData);
            if (el == null || el == this) {
                return null;
            }
            String v = FormUtil.getElementPropertyValue(el, formData);
            return v == null ? "" : v;
        };
    }

    /** A message holds no data. */
    @Override
    public FormRowSet formatData(FormData formData) {
        return null;
    }

    @Override
    public Boolean selfValidate(FormData formData) {
        return true;
    }
}
