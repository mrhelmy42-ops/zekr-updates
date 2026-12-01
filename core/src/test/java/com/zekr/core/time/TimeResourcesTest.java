package com.zekr.core.time;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

/** موارد الوقت والتاريخ: العربي والإنجليزي نفس الأسماء وطول القوايم ومتغيرات الأرقام */
public class TimeResourcesTest {
    private static Document doc(String path) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new File(path));
    }

    private static HashMap<String, String> strings(Document d) {
        NodeList n = d.getElementsByTagName("string");
        HashMap<String, String> m = new HashMap<>();
        for (int i = 0; i < n.getLength(); i++) m.put(((Element) n.item(i)).getAttribute("name"), n.item(i).getTextContent());
        return m;
    }

    private static HashMap<String, Integer> arrays(Document d) {
        NodeList n = d.getElementsByTagName("string-array");
        HashMap<String, Integer> m = new HashMap<>();
        for (int i = 0; i < n.getLength(); i++) {
            Element e = (Element) n.item(i);
            NodeList items = e.getElementsByTagName("item");
            for (int j = 0; j < items.getLength(); j++) assertFalse(e.getAttribute("name"), items.item(j).getTextContent().trim().isEmpty());
            m.put(e.getAttribute("name"), items.getLength());
        }
        return m;
    }

    private static String ph(String s) {
        Matcher m = Pattern.compile("%%\\d\\$[sd]").matcher(s);
        StringBuilder b = new StringBuilder();
        while (m.find()) b.append(m.group());
        return b.toString();
    }

    @Test public void arabicAndEnglishMatch() throws Exception {
        Document ar = doc("src/main/res/values/time.xml"), en = doc("src/main/res/values-en/time.xml");
        HashMap<String, String> sa = strings(ar), se = strings(en);
        assertEquals(sa.keySet(), se.keySet());
        for (String k : sa.keySet()) assertEquals(k, ph(sa.get(k)), ph(se.get(k)));
        assertEquals(arrays(ar), arrays(en));
    }

    @Test public void arrayLengths() throws Exception {
        HashMap<String, Integer> a = arrays(doc("src/main/res/values/time.xml"));
        assertEquals(12, (int) a.get("hijri_months"));
        assertEquals(12, (int) a.get("greg_months"));
        assertEquals(7, (int) a.get("hijri_events"));
        assertEquals(7, (int) a.get("hijri_events_today"));
        assertEquals(7, (int) a.get("weekdays"));
        assertEquals(6, (int) a.get("prayer_names6"));
        assertEquals(Hijri.EVENTS, (int) a.get("hijri_events"));
    }

    @Test public void adhkarDefaultsExist() throws Exception {
        HashMap<String, Integer> a = arrays(doc("src/main/res/values/adhkar.xml"));
        assertEquals(31, (int) a.get("adhkar_general"));
        assertEquals(11, (int) a.get("adhkar_morning"));
        assertEquals(11, (int) a.get("adhkar_evening"));
        assertEquals(7, (int) a.get("adhkar_friday"));
    }

    /** كل مفتاح طقس بيرجّعه Weather.key لازم يكون ليه نص عربي وإنجليزي */
    @Test public void weatherKeysHaveStrings() throws Exception {
        String src = new String(java.nio.file.Files.readAllBytes(new File("src/main/java/com/zekr/core/time/Weather.java").toPath()), "UTF-8");
        HashMap<String, String> ar = strings(doc("src/main/res/values/time.xml")), en = strings(doc("src/main/res/values-en/time.xml"));
        Matcher m = Pattern.compile("\"(wx_\\w+)\"").matcher(src);
        int n = 0;
        while (m.find()) { n++; assertEquals(m.group(1), true, ar.containsKey(m.group(1)) && en.containsKey(m.group(1))); }
        assertEquals(8, n);
    }
}
