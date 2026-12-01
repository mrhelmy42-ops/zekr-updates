package com.zekr.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** تطابق strings.xml عربي/إنجليزي: نفس الأسماء، ونفس عدد/ترتيب متغيرات الأرقام والنصوص */
public class StringsTest {
    private static HashMap<String, String> load(String dir, HashSet<String> untranslatable) throws Exception {
        Document d = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File("src/main/res/" + dir + "/strings.xml"));
        NodeList n = d.getElementsByTagName("string");
        HashMap<String, String> m = new HashMap<>();
        for (int i = 0; i < n.getLength(); i++) {
            Element e = (Element) n.item(i);
            if (untranslatable != null && "false".equals(e.getAttribute("translatable"))) untranslatable.add(e.getAttribute("name"));
            m.put(e.getAttribute("name"), e.getTextContent());
        }
        return m;
    }

    private static String placeholders(String s) {
        Matcher m = Pattern.compile("%\\d\\$[sd]").matcher(s);
        StringBuilder b = new StringBuilder();
        while (m.find()) b.append(m.group()).append(' ');
        return b.toString();
    }

    @Test public void arabicAndEnglishMatch() throws Exception {
        HashSet<String> fixed = new HashSet<>();
        HashMap<String, String> ar = load("values", fixed), en = load("values-en", null);
        HashSet<String> arNames = new HashSet<>(ar.keySet());
        arNames.removeAll(fixed);
        assertEquals(arNames, en.keySet());
        for (String k : en.keySet()) {
            assertFalse(k, en.get(k).trim().isEmpty());
            assertEquals(k, placeholders(ar.get(k)), placeholders(en.get(k)));
        }
    }

    @Test public void everyStringUsedByUpdaterExists() throws Exception {
        HashMap<String, String> ar = load("values", null);
        for (String k : new String[]{"upd_title", "upd_current", "upd_err_check", "upd_err_sha", "upd_err_key", "upd_downloading", "yes", "no"})
            assertTrue(k, ar.containsKey(k));
    }
}
