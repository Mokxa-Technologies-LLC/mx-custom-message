package com.mokxa.joget.custommessage;

import jakarta.servlet.http.HttpServletRequest;
import org.joget.apps.app.model.AppDefinition;
import org.joget.apps.app.model.EnvironmentVariable;
import org.joget.apps.app.model.UiHtmlInjectorPluginAbstract;
import org.joget.apps.app.service.AppPluginUtil;
import org.joget.apps.app.service.AppService;
import org.joget.apps.app.service.AppUtil;
import org.joget.commons.util.LogUtil;
import org.joget.plugin.base.PluginProperty;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Site-wide banner (UI HTML Injector, Joget 9.1+). On every userview page of an app it shows a banner built from that
 * app's environment variables - no menu or form needs changing:
 * <ul>
 *   <li>{@code cm_banner_message} (required; rich text, hash variables)</li>
 *   <li>{@code cm_banner_title}, {@code cm_banner_type} (info, success, warning, danger, neutral or words like urgent),
 *   {@code cm_banner_style} (banner, toast, solid, soft)</li>
 *   <li>{@code cm_banner_from}, {@code cm_banner_until} (yyyy-MM-dd [HH:mm]), {@code cm_banner_audience}
 *   (usernames, group ids, loggedIn, anonymous), {@code cm_banner_dismissible} (false to keep it on screen)</li>
 * </ul>
 * Injector shape follows jogetoss/joget-maintenance-mode MaintenanceBannerUiHtmlInjector (Apache-2.0).
 */
public class CustomMessageBanner extends UiHtmlInjectorPluginAbstract {

    @Override
    public String getName() {
        return "Custom Message Banner";
    }

    @Override
    public String getVersion() {
        return Activator.VERSION;
    }

    @Override
    public String getDescription() {
        return AppPluginUtil.getMessage("custommessage.banner.desc", getClassName(), Activator.MESSAGES);
    }

    @Override
    public String getClassName() {
        return getClass().getName();
    }

    @Override
    public PluginProperty[] getPluginProperties() {
        return null;
    }

    @Override
    public Object execute(Map properties) {
        return null;
    }

    @Override
    public String[] getInjectUrlPatterns() {
        return new String[]{"/web/userview/**", "/web/embed/userview/**"};
    }

    /** The theme keeps the page body when it switches pages by AJAX, so the banner stays without being injected again. */
    @Override
    public boolean isIncludeForAjaxThemePageSwitching() {
        return false;
    }

    @Override
    public String getHtml(HttpServletRequest request) {
        try {
            // A userview is forwarded to a JSP: the browser's URL is in the forward attribute (Joget's own
            // AppUtil.getInjectionHtml matches the patterns against it the same way).
            String appId = MessageUtil.appIdFromPath(
                    MessageUtil.originalUri(request.getAttribute("jakarta.servlet.forward.request_uri"), request.getRequestURI()),
                    request.getContextPath());
            if (appId == null) {
                return "";
            }
            AppService appService = (AppService) AppUtil.getApplicationContext().getBean("appService");
            AppDefinition appDef = appService.getPublishedAppDefinition(appId);
            if (appDef == null || appDef.getEnvironmentVariableList() == null) {
                return "";
            }
            Map<String, String> env = new HashMap<>();
            for (EnvironmentVariable v : appDef.getEnvironmentVariableList()) {
                if (v.getId() != null && v.getId().startsWith("cm_banner_")) {
                    env.put(v.getId(), v.getValue() == null ? "" : v.getValue());
                }
            }
            String raw = env.get(MessageUtil.ENV_MESSAGE);
            if (MessageUtil.blank(raw)) {
                return "";
            }
            String body = Runtime.richHtml(raw, appDef);
            String title = Runtime.text(env.get(MessageUtil.ENV_TITLE), appDef);
            Message m = MessageUtil.banner(env, body, title, new Date(), Runtime::inAudience);
            if (m == null) {
                return "";
            }
            boolean top = !"toast".equals(m.style);
            return Runtime.assets() + MessageUtil.render(m)
                    + (top ? "<script>(function(){var b=document.getElementById('cm-site-banner');"
                            + "if(b&&document.body){document.body.insertBefore(b,document.body.firstChild);}})();</script>" : "");
        } catch (Exception e) {
            LogUtil.error(getClassName(), e, "Cannot render the custom message banner");
            return "";
        }
    }
}
