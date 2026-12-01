package com.zekr.remote;

import java.util.HashMap;

/** قيم إعدادات الساعة الحالية (بتتحدّث مع كل تغيير) علشان المعاينة الحيّة تستعملها */
final class Store {
    private Store() {}
    static final HashMap<String, Integer> values = new HashMap<>();
}
