package com.zekr.core.schema;

import java.util.HashMap;

/** قوايم الاختيارات (مولَّد من سكربت الجرد؛ الأسماء في settings.xml). لا تعدّله بإيدك */
public final class Lists {
    private Lists() {}
    private static final HashMap<String, String[]> NAMES = new HashMap<>();
    private static final HashMap<String, int[]> NUMS = new HashMap<>();
    private static final HashMap<String, String> UNIT = new HashMap<>();
    static {
        NAMES.put("palette", new String[]{"l_palette_0", "l_palette_1", "l_palette_2", "l_palette_3", "l_palette_4", "l_palette_5", "l_palette_6", "l_palette_7", "l_palette_8", "l_palette_9", "l_palette_10", "l_palette_11", "l_palette_12", "l_palette_13", "l_palette_14", "l_palette_15", "l_palette_16", "l_palette_17", "l_palette_18", "l_palette_19"});
        NAMES.put("faces", new String[]{"l_faces_0", "l_faces_1", "l_faces_2", "l_faces_3"});
        NAMES.put("frames", new String[]{"l_frames_0", "l_frames_1", "l_frames_2", "l_frames_3", "l_frames_4", "l_frames_5", "l_frames_6", "l_frames_7", "l_frames_8"});
        NAMES.put("shapes", new String[]{"l_shapes_0", "l_shapes_1", "l_shapes_2", "l_shapes_3", "l_shapes_4", "l_shapes_5", "l_shapes_6", "l_shapes_7", "l_shapes_8", "l_shapes_9", "l_shapes_10", "l_shapes_11", "l_shapes_12"});
        NAMES.put("themes", new String[]{"l_themes_0", "l_themes_1", "l_themes_2", "l_themes_3", "l_themes_4", "l_themes_5", "l_themes_6", "l_themes_7", "l_themes_8"});
        NAMES.put("city", new String[]{"l_city_0", "l_city_1", "l_city_2", "l_city_3", "l_city_4", "l_city_5", "l_city_6", "l_city_7", "l_city_8", "l_city_9", "l_city_10", "l_city_11", "l_city_12", "l_city_13", "l_city_14", "l_city_15", "l_city_16", "l_city_17", "l_city_18", "l_city_19", "l_city_20", "l_city_21", "l_city_22", "l_city_23", "l_city_24", "l_city_25", "l_city_26", "l_city_27", "l_city_28"});
        NAMES.put("method", new String[]{"l_method_0", "l_method_1", "l_method_2"});
        NAMES.put("seasontest", new String[]{"l_seasontest_0", "l_seasontest_1", "l_seasontest_2"});
        NAMES.put("gdir", new String[]{"l_gdir_0", "l_gdir_1", "l_gdir_2"});
        NAMES.put("pulse", new String[]{"l_pulse_0", "l_pulse_1", "l_pulse_2"});
        NAMES.put("anim", new String[]{"l_anim_0", "l_anim_1", "l_anim_2", "l_anim_3"});
        NAMES.put("zmode", new String[]{"l_zmode_0", "l_zmode_1", "l_zmode_2"});
        NAMES.put("zside", new String[]{"l_zside_0", "l_zside_1", "l_zside_2"});
        NAMES.put("zfanim", new String[]{"l_zfanim_0", "l_zfanim_1", "l_zfanim_2", "l_zfanim_3", "l_zfanim_4", "l_zfanim_5"});
        NAMES.put("occevery", new String[]{"l_occevery_0", "l_occevery_1", "l_occevery_2"});
        NAMES.put("wifistyle", new String[]{"l_wifistyle_0", "l_wifistyle_1", "l_wifistyle_2", "l_wifistyle_3", "l_wifistyle_4", "l_wifistyle_5", "l_wifistyle_6", "l_wifistyle_7", "l_wifistyle_8", "l_wifistyle_9", "l_wifistyle_10", "l_wifistyle_11"});
        NAMES.put("wifinameside", new String[]{"l_wifinameside_0", "l_wifinameside_1"});
        NAMES.put("lang", new String[]{"l_lang_0", "l_lang_1", "l_lang_2"});
        NAMES.put("night", new String[]{"l_night_0", "l_night_1", "l_night_2"});
        NAMES.put("autohide", new String[]{"l_autohide_0", "l_autohide_1", "l_autohide_2", "l_autohide_3", "l_autohide_4"});
        NAMES.put("photosec", new String[]{"l_photosec_0", "l_photosec_1", "l_photosec_2", "l_photosec_3"});
        NAMES.put("palette2", new String[]{"l_palette_0", "l_palette_1", "l_palette_2", "l_palette_3", "l_palette_4", "l_palette_5", "l_palette_6", "l_palette_7", "l_palette_8", "l_palette_9", "l_palette_10", "l_palette_11", "l_palette_12", "l_palette_13", "l_palette_14", "l_palette_15", "l_palette_16", "l_palette_17", "l_palette_18", "l_palette_19", "l_palette_custom"});
        NAMES.put("tint", new String[]{"l_fcolor_auto_0", "l_palette_0", "l_palette_1", "l_palette_2", "l_palette_3", "l_palette_4", "l_palette_5", "l_palette_6", "l_palette_7", "l_palette_8", "l_palette_9", "l_palette_10", "l_palette_11", "l_palette_12", "l_palette_13", "l_palette_14", "l_palette_15", "l_palette_16", "l_palette_17", "l_palette_18", "l_palette_19", "l_palette_custom"});
        NAMES.put("islandbg", new String[]{"l_islandbg_0", "l_islandbg_1", "l_islandbg_2", "l_islandbg_3"});
        NAMES.put("zwhere", new String[]{"l_zwhere_0", "l_zwhere_1", "l_zwhere_2", "l_zwhere_3", "l_zwhere_4"});
        NAMES.put("cframes", new String[]{"l_cframes_0", "l_cframes_1", "l_cframes_2", "l_cframes_3", "l_cframes_4", "l_cframes_5", "l_cframes_6"});
        NAMES.put("islandmode", new String[]{"l_islandmode_0", "l_islandmode_1", "l_islandmode_2"});
        NAMES.put("islandpos", new String[]{"l_islandpos_0", "l_islandpos_1"});
        NAMES.put("photofit", new String[]{"l_photofit_0", "l_photofit_1"});
        NAMES.put("photofx", new String[]{"l_photofx_0", "l_photofx_1"});
        NAMES.put("keywin", new String[]{"l_keywin_0", "l_keywin_1", "l_keywin_2"});
        NAMES.put("style", new String[]{"l_style_0", "l_style_1", "l_style_2"});
        NAMES.put("keyact", new String[]{"l_keyact_0", "l_keyact_1", "l_keyact_2", "l_keyact_3", "l_keyact_4", "l_keyact_5", "l_keyact_6", "l_keyact_7"});
        NAMES.put("ledmode", new String[]{"l_ledmode_0", "l_ledmode_1", "l_ledmode_2", "l_ledmode_3"});
        NAMES.put("shapeside", new String[]{"l_shapeside_0", "l_shapeside_1", "l_shapeside_2"});
        NAMES.put("fanim", new String[]{"l_fanim_0", "l_fanim_1", "l_fanim_2"});
        NAMES.put("gframe", new String[]{"l_frames_0", "l_gframe_auto_0", "l_frames_1", "l_frames_2", "l_frames_3", "l_frames_4", "l_frames_5", "l_frames_6", "l_frames_7", "l_frames_8"});
        NAMES.put("gshape", new String[]{"l_gshape_auto_0", "l_shapes_0", "l_shapes_1", "l_shapes_2", "l_shapes_3", "l_shapes_4", "l_shapes_5", "l_shapes_6", "l_shapes_7", "l_shapes_8", "l_shapes_9", "l_shapes_10", "l_shapes_11", "l_shapes_12"});
        NAMES.put("fcolor", new String[]{"l_fcolor_auto_0", "l_palette_0", "l_palette_1", "l_palette_2", "l_palette_3", "l_palette_4", "l_palette_5", "l_palette_6", "l_palette_7", "l_palette_8", "l_palette_9", "l_palette_10", "l_palette_11", "l_palette_12", "l_palette_13", "l_palette_14", "l_palette_15", "l_palette_16", "l_palette_17", "l_palette_18", "l_palette_19"});
        NUMS.put("infosec", new int[]{3, 5, 8}); UNIT.put("infosec", "u_sec");
        NUMS.put("interval", new int[]{10, 15, 30, 60, 120, 300}); UNIT.put("interval", "u_sec");
        NUMS.put("dur", new int[]{4, 6, 8, 12}); UNIT.put("dur", "u_sec");
        NUMS.put("pdur", new int[]{30, 60, 120, 180, 300}); UNIT.put("pdur", "u_sec");
        NUMS.put("gdur", new int[]{10, 20, 30, 60, 120}); UNIT.put("gdur", "u_sec");
        NUMS.put("hidefor", new int[]{10, 20, 30, 60}); UNIT.put("hidefor", "u_sec");
        NUMS.put("ssidle", new int[]{1, 2, 5, 10, 15, 30}); UNIT.put("ssidle", "u_min");
        NUMS.put("ssalpha", new int[]{60, 80, 90, 100}); UNIT.put("ssalpha", "u_pct");
    }

    /** أسماء موارد النصوص لخيارات القايمة (null لو القايمة رقمية أو ديناميكية) */
    public static String[] names(String id) { return NAMES.get(id); }
    public static int[] nums(String id) { return NUMS.get(id); }
    public static String unitRes(String id) { return UNIT.get(id); }
    /** القوايم الديناميكية: الخطوط (بتتحدد من الجهاز) */
    public static boolean isDynamic(String id) { return "fonts".equals(id); }
    public static boolean exists(String id) { return NAMES.containsKey(id) || NUMS.containsKey(id) || isDynamic(id); }
    /** عدد الخيارات (-1 للديناميكي، -2 لو القايمة مش موجودة) */
    public static int size(String id) {
        String[] n = NAMES.get(id); if (n != null) return n.length;
        int[] v = NUMS.get(id); if (v != null) return v.length;
        return isDynamic(id) ? -1 : -2;
    }
}
