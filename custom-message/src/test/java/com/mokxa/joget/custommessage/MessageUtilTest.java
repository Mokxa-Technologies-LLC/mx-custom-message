package com.mokxa.joget.custommessage;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MessageUtilTest {

    @Test
    void conditions() {
        assertTrue(MessageUtil.test("always", "", ""));
        assertTrue(MessageUtil.test("equals", "High", "high"));
        assertTrue(MessageUtil.test("equals", "a;high", "high"));
        assertFalse(MessageUtil.test("equals", "higher", "high"));
        assertTrue(MessageUtil.test("notEquals", "low", "high"));
        assertTrue(MessageUtil.test("contains", "Urgent request", "urgent"));
        assertTrue(MessageUtil.test("in", "B", "a, b ,c"));
        assertFalse(MessageUtil.test("notIn", "B", "a,b"));
        assertTrue(MessageUtil.test("empty", "  ", null));
        assertTrue(MessageUtil.test("notEmpty", "x", null));
        assertTrue(MessageUtil.test("greaterThan", "10,000", "5000"));
        assertFalse(MessageUtil.test("lessThan", "abc", "5"));
        assertTrue(MessageUtil.test("bogus", "x", "y"));
    }

    @Test
    void types() {
        assertEquals("success", MessageUtil.typeOf("Approved"));
        assertEquals("warning", MessageUtil.typeOf("in_progress"));
        assertEquals("danger", MessageUtil.typeOf("ERROR"));
        assertEquals("info", MessageUtil.typeOf("info"));
        assertEquals("", MessageUtil.typeOf("banana"));
    }

    @Test
    void window() {
        Date now = MessageUtil.parseDate("2026-12-08 10:00");
        assertNotNull(now);
        assertTrue(MessageUtil.inWindow("", "", now));
        assertTrue(MessageUtil.inWindow("2026-12-01", "2026-12-08", now));
        assertFalse(MessageUtil.inWindow("2026-12-09", "", now));
        assertFalse(MessageUtil.inWindow("", "2026-12-08 09:59", now));
        assertTrue(MessageUtil.inWindow("not a date", "", now));
        assertNotNull(MessageUtil.parseDate("2026-12-08 10:00:00.0"));
    }

    @Test
    void audience() {
        assertTrue(MessageUtil.inAudience("", "u", false, null));
        assertTrue(MessageUtil.inAudience("hr, finance", "u", false, Arrays.asList("finance")));
        assertTrue(MessageUtil.inAudience("alice", "alice", false, null));
        assertFalse(MessageUtil.inAudience("alice", "roguest", true, null));
        assertTrue(MessageUtil.inAudience("anonymous", "roleAnonymous", true, null));
        assertTrue(MessageUtil.inAudience("loggedIn", "bob", false, null));
        assertFalse(MessageUtil.inAudience("loggedIn", "", true, null));
    }

    @Test
    void tokensAreEscaped() {
        Map<String, String> v = new HashMap<>();
        v.put("name", "<b>Bob</b>");
        String out = MessageUtil.fillTokens("Hi {name}, {missing}", v::get, false);
        assertEquals("Hi &lt;b&gt;Bob&lt;/b&gt;, {missing}", out);
        String live = MessageUtil.fillTokens("{name}", v::get, true);
        assertTrue(live.contains("data-cm-token=\"name\""));
        assertTrue(live.contains("&lt;b&gt;"));
        assertEquals(Arrays.asList("a", "b"), MessageUtil.tokens("{a} {b} {a}"));
    }

    @Test
    void renderIsSafe() {
        Message m = new Message();
        m.type = "custom\" onclick=\"x";
        m.style = "toast";
        m.icon = "fas fa-x\" onmouseover=\"y";
        m.accent = "red;background:url(x)";
        m.titleHtml = "T";
        m.dismissible = true;
        m.rememberDismiss = true;
        m.key = "k1";
        m.position = "bottom-left";
        String h = MessageUtil.render(m);
        assertFalse(h.contains("onclick"));
        assertFalse(h.contains("onmouseover=")); assertTrue(h.contains("class=\"fas fa-x onmouseovery\""));
        assertFalse(h.contains("url("));
        assertTrue(h.contains("cm-info"));
        assertTrue(h.contains("cm-pos-bottom-left"));
        assertTrue(h.contains("data-cm-key=\"k1\""));
        assertTrue(h.contains("cm-close"));

        Message c = new Message();
        c.type = "custom";
        c.accent = "#123456";
        assertTrue(MessageUtil.render(c).contains("--cm-c:#123456"));
        c.icon = "none";
        assertFalse(MessageUtil.render(c).contains("cm-ico"));
    }

    @Test
    void cell() {
        String h = MessageUtil.cell("success", "dot", "Approved", "", null, null, null);
        assertTrue(h.contains("border-radius:50%"));
        assertTrue(h.contains("Approved"));
        assertTrue(MessageUtil.cell("x", "pill", "a", "fa\"><script>", null, null, null).contains("fascript"));
    }

    @Test
    void appIdFromPath() {
        assertEquals("crm", MessageUtil.appIdFromPath("/jw/web/userview/crm/main/_/home", "/jw"));
        assertEquals("crm", MessageUtil.appIdFromPath("/jw/web/embed/userview/crm/main", "/jw"));
        assertEquals("a_b-1", MessageUtil.appIdFromPath("/web/userview/a_b-1", ""));
        assertEquals("crm", MessageUtil.appIdFromPath("/jw/web/userview/crm/main;jsessionid=x", "/jw"));
        assertNull(MessageUtil.appIdFromPath("/jw/web/console/home", "/jw"));
        assertNull(MessageUtil.appIdFromPath("/jw/web/userview/../x", "/jw"));
        assertNull(MessageUtil.appIdFromPath(null, "/jw"));
        // forwarded to the userview JSP: the original URL wins
        assertEquals("crm", MessageUtil.appIdFromPath(MessageUtil.originalUri("/jw/web/userview/crm/main", "/jw/WEB-INF/jsp/userview/userview.jsp"), "/jw"));
        assertNull(MessageUtil.appIdFromPath(MessageUtil.originalUri(null, "/jw/WEB-INF/jsp/userview/userview.jsp"), "/jw"));
    }

    @Test
    void banner() {
        Date now = MessageUtil.parseDate("2026-12-08 10:00");
        Map<String, String> env = new HashMap<>();
        assertNull(MessageUtil.banner(env, "x", "", now, a -> true));
        env.put(MessageUtil.ENV_MESSAGE, "Hello");
        env.put(MessageUtil.ENV_TYPE, "urgent");
        Message m = MessageUtil.banner(env, "Hello", "T <b>", now, a -> true);
        assertNotNull(m);
        assertEquals("danger", m.type);
        assertEquals("banner", m.style);
        assertEquals("T &lt;b&gt;", m.titleHtml);
        assertTrue(m.dismissible && m.rememberDismiss);
        assertTrue(MessageUtil.render(m).contains("id=\"cm-site-banner\""));
        env.put(MessageUtil.ENV_DISMISSIBLE, "FALSE");
        env.put(MessageUtil.ENV_STYLE, "javascript");
        m = MessageUtil.banner(env, "Hello", "", now, a -> true);
        assertFalse(m.dismissible);
        assertEquals("banner", m.style);
        env.put(MessageUtil.ENV_UNTIL, "2026-12-07");
        assertNull(MessageUtil.banner(env, "Hello", "", now, a -> true));
        env.remove(MessageUtil.ENV_UNTIL);
        env.put(MessageUtil.ENV_AUDIENCE, "hr");
        assertNull(MessageUtil.banner(env, "Hello", "", now, a -> false));
        assertNotNull(MessageUtil.banner(env, "Hello", "", now, a -> a.equals("hr")));
        String k1 = MessageUtil.banner(env, "Hello", "", now, a -> true).key;
        env.put(MessageUtil.ENV_MESSAGE, "Hello again");
        assertNotEquals(k1, MessageUtil.banner(env, "Hello again", "", now, a -> true).key);
    }
}
