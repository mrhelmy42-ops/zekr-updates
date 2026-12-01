package com.zekr.core;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** كل R.string.X و R.array.X مكتوبة في الكود لازم تكون معرّفة في res (عربي وإنجليزي) في أي وحدة، علشان البناء ما يفشلش بـ «cannot find symbol R.string.X» */
public class ResourceRefsTest {
    private static final String[] MODS = {"core", "clock", "remote"};

    private static File root() {
        File d = new File(System.getProperty("user.dir")).getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile()) if (new File(d, "settings.gradle").exists()) return d;
        return new File("..");
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static void walk(File d, Set<File> out, String ext) {
        File[] l = d.listFiles();
        if (l == null) return;
        for (File f : l) { if (f.isDirectory()) walk(f, out, ext); else if (f.getName().endsWith(ext)) out.add(f); }
    }

    private static Set<String> defined(File root, String values) throws Exception {
        Set<String> s = new HashSet<>();
        Pattern p = Pattern.compile("<(?:string|string-array|array|integer-array|bool)\\s+name=\"([^\"]+)\"");
        for (String m : MODS) {
            Set<File> fs = new HashSet<>();
            walk(new File(root, m + "/src/main/res/" + values), fs, ".xml");
            for (File f : fs) { Matcher mt = p.matcher(read(f)); while (mt.find()) s.add(mt.group(1)); }
        }
        return s;
    }

    @Test public void everyReferencedStringExistsInBothLanguages() throws Exception {
        File root = root();
        Set<String> ar = defined(root, "values"), en = defined(root, "values-en");
        // translatable=false تتعدّى في الإنجليزي
        Set<String> fixed = new HashSet<>();
        Pattern nt = Pattern.compile("name=\"([^\"]+)\"[^>]*translatable=\"false\"");
        for (String m : MODS) {
            Set<File> fs = new HashSet<>();
            walk(new File(root, m + "/src/main/res/values"), fs, ".xml");
            for (File f : fs) { Matcher mt = nt.matcher(read(f)); while (mt.find()) fixed.add(mt.group(1)); }
        }
        Set<File> src = new HashSet<>();
        for (String m : MODS) walk(new File(root, m + "/src/main/java"), src, ".java");
        Pattern ref = Pattern.compile("(?<!android\\.)\\bR\\.(string|array)\\.(\\w+)");
        StringBuilder bad = new StringBuilder();
        int n = 0;
        for (File f : src) {
            Matcher mt = ref.matcher(read(f));
            while (mt.find()) {
                n++;
                String name = mt.group(2);
                if (!ar.contains(name)) bad.append(f.getName()).append(": ").append(name).append(" (ar)\n");
                if (!en.contains(name) && !fixed.contains(name)) bad.append(f.getName()).append(": ").append(name).append(" (en)\n");
            }
        }
        assertTrue("no references scanned", n > 50);
        assertTrue("missing resources:\n" + bad, bad.length() == 0);
    }

    private static Set<String> definedIn(File root, String mod) throws Exception {
        Set<String> s = new HashSet<>();
        Pattern p = Pattern.compile("<(?:string|string-array|array|integer-array|bool)\\s+name=\"([^\"]+)\"");
        Set<File> fs = new HashSet<>();
        walk(new File(root, mod + "/src/main/res"), fs, ".xml");
        for (File f : fs) { Matcher mt = p.matcher(read(f)); while (mt.find()) s.add(mt.group(1)); }
        return s;
    }

    /** مع nonTransitiveRClass: R.string.X بدون com.zekr.core. لازم تكون معرّفة في نفس وحدة الملف (مش في core) */
    @Test public void unqualifiedRefsResolveInOwnModule() throws Exception {
        File root = root();
        StringBuilder bad = new StringBuilder();
        for (String m : MODS) {
            Set<String> own = definedIn(root, m);
            Set<File> src = new HashSet<>();
            walk(new File(root, m + "/src/main/java"), src, ".java");
            Pattern ref = Pattern.compile("(?<![\\w.])R\\.(string|array)\\.(\\w+)");
            for (File f : src) {
                String txt = read(f);
                Set<String> scope = txt.contains("import com.zekr.core.R;") ? definedIn(root, "core") : own;
                Matcher mt = ref.matcher(txt);
                while (mt.find()) if (!scope.contains(mt.group(2))) bad.append(m).append("/").append(f.getName()).append(": ").append(mt.group(2)).append("\n");
            }
        }
        assertTrue("use com.zekr.core.R.string.X for core strings:\n" + bad, bad.length() == 0);
    }

    /** كل ملفات res/*.xml لازم تكون XML سليم (مثلًا & لازم تتكتب &amp;) */
    @Test public void resourceXmlIsWellFormed() throws Exception {
        File root = root();
        StringBuilder bad = new StringBuilder();
        for (String m : MODS) {
            Set<File> fs = new HashSet<>();
            walk(new File(root, m + "/src/main/res"), fs, ".xml");
            for (File f : fs) {
                try {
                    javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f);
                } catch (Exception e) { bad.append(m).append("/").append(f.getName()).append(": ").append(e.getMessage()).append("\n"); }
            }
        }
        assertTrue("bad xml:\n" + bad, bad.length() == 0);
    }
}
