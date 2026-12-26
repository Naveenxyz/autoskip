package dev.autoskip;

import java.util.Locale;

/** What can be skipped, and in which apps. No Android dependencies, so it runs in plain JVM tests. */
final class Rules {
    enum Kind {
        // In the order they come up in an episode; the settings screen relies on this.
        RECAP("recap", "Recaps", "The \"previously on\" part", true, "skip recap"),
        INTRO("intro", "Openings", "The opening song", true, "skip intro", "skip opening"),
        CREDITS("credits", "Endings", "The ending song and credits", true, "skip credits", "skip ending"),
        PREVIEW("preview", "Previews", "The teaser for the next episode", true, "skip preview");

        final String key, title, about;
        final boolean on;
        final String[] labels;

        Kind(String key, String title, String about, boolean on, String... labels) {
            this.key = key; this.title = title; this.about = about; this.on = on; this.labels = labels;
        }
    }

    static final class App {
        final String pkg, name, note;
        final boolean on;

        App(String pkg, String name, boolean on, String note) {
            this.pkg = pkg; this.name = name; this.on = on; this.note = note;
        }

        String enabledKey() { return pkg + "/enabled"; }
        String key(Kind k) { return pkg + "/" + k.key; }
    }

    static final String TEST_PKG = "dev.autoskip.testplayer";

    static final App[] APPS = {
        new App("com.crunchyroll.crunchyroid", "Crunchyroll", true, null),
        new App("com.netflix.ninja", "Netflix", false, "Not tested yet. Netflix may hide its skip buttons."),
        new App(TEST_PKG, "Test player", true, null),
    };

    static App app(CharSequence pkg) {
        if (pkg != null) for (App a : APPS) if (a.pkg.contentEquals(pkg)) return a;
        return null;
    }

    /** Label must be the whole text, or be followed by punctuation ("Skip Intro, button"). */
    static Kind match(CharSequence raw) {
        if (raw == null || raw.length() > 80) return null;
        String s = raw.toString().trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        for (Kind k : Kind.values()) for (String l : k.labels) {
            if (!s.startsWith(l)) continue;
            if (s.length() == l.length()) return k;
            char c = s.charAt(l.length());
            if (c != ' ' && !Character.isLetterOrDigit(c)) return k;
        }
        return null;
    }

    private Rules() {}
}
