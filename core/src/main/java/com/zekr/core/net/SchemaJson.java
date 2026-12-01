package com.zekr.core.net;

import com.zekr.core.schema.Schema;
import com.zekr.core.schema.Setting;

import java.util.Map;

/** تحويل المخطط والقيم لـ JSON (من غير مكتبات، دالة صافية بتتختبر). الساعة بتبعته والريموت بيبني منه شاشاته */
public final class SchemaJson {
    private SchemaJson() {}

    public static final int VERSION = 1;

    public static String esc(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' || ch == '\\') b.append('\\').append(ch);
            else if (ch < 0x20) b.append(String.format("\\u%04x", (int) ch));
            else b.append(ch);
        }
        return b.append('"').toString();
    }

    private static String q(String s) { return s == null ? "null" : esc(s); }

    public static String settings() {
        StringBuilder b = new StringBuilder("[");
        boolean first = true;
        for (Setting s : Schema.all()) {
            if (!first) b.append(',');
            first = false;
            b.append("{\"k\":").append(esc(s.key)).append(",\"t\":").append(s.type)
                    .append(",\"d\":").append(s.def).append(",\"min\":").append(s.min).append(",\"max\":").append(s.max)
                    .append(",\"um\":").append(s.uiMin).append(",\"ux\":").append(s.uiMax).append(",\"st\":").append(s.step)
                    .append(",\"u\":").append(q(s.unit)).append(",\"l\":").append(q(s.list))
                    .append(",\"s\":").append(esc(s.section)).append(",\"lv\":").append(s.level)
                    .append(",\"p\":").append(s.pro ? 1 : 0).append(",\"h\":").append(s.hidden ? 1 : 0).append('}');
        }
        return b.append(']').toString();
    }

    public static String values(Map<String, Integer> m) {
        StringBuilder b = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Integer> e : m.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(esc(e.getKey())).append(':').append(e.getValue());
        }
        return b.append('}').toString();
    }

    public static String schema(String appVer, Map<String, Integer> values) {
        return "{\"v\":" + VERSION + ",\"app\":" + esc(appVer) + ",\"settings\":" + settings() + ",\"values\":" + values(values) + "}";
    }
}
