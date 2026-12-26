package dev.autoskip;

public class RulesTest {
    static void eq(String in, Rules.Kind want) {
        Rules.Kind got = Rules.match(in);
        if (got != want) throw new AssertionError("'" + in + "' -> " + got + ", want " + want);
    }
    public static void main(String[] a) {
        eq("SKIP INTRO", Rules.Kind.INTRO);
        eq("  Skip\n Intro ", Rules.Kind.INTRO);
        eq("Skip Intro, button", Rules.Kind.INTRO);
        eq("SKIP CREDITS", Rules.Kind.CREDITS);
        eq("SKIP RECAP", Rules.Kind.RECAP);
        eq("SKIP PREVIEW", Rules.Kind.PREVIEW);
        for (String s : new String[]{null, "", "SKIP", "Skip Next", "Next Episode", "SKIP AND EXPLORE",
            "Skip introductions", "Skip intro automatically", "How to skip intro"}) eq(s, null);
        if (Rules.app("com.crunchyroll.crunchyroid") == null || Rules.app("com.other") != null || Rules.app(null) != null)
            throw new AssertionError("app lookup");
        System.out.println("RulesTest passed");
    }
}
