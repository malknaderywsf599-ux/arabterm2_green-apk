package com.termux.app;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * ArabTerm: copies the bundled files (menu.sh, server.js, ...) from the APK assets into
 * $HOME/arabterm and hooks first-run.sh into $HOME/.bashrc. Never throws; never blocks the UI.
 */
final class ArabTermFirstRun {
    private static final String VERSION = "2";
    private static final String HOOK = "[ -f \"$HOME/arabterm/first-run.sh\" ] && . \"$HOME/arabterm/first-run.sh\"";

    private ArabTermFirstRun() { }

    static void run(final Context ctx) {
        try { writeTheme(ctx); } catch (Throwable ignored) { }
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try { extract(ctx); } catch (Throwable ignored) { }
            }
        }, "arabterm-firstrun");
        t.start();
    }

    /** Green terminal theme (only if the user has no colors.properties yet). */
    static void writeTheme(Context ctx) throws IOException {
        File dir = new File(new File(ctx.getFilesDir(), "home"), ".termux");
        File f = new File(dir, "colors.properties");
        if (f.exists() || (!dir.isDirectory() && !dir.mkdirs())) return;
        String s = "background=#000000\n"
                + "foreground=#3FB950\n"
                + "cursor=#7CFF8E\n"
                + "color0=#000000\ncolor1=#E5534B\ncolor2=#3FB950\ncolor3=#D4A72C\n"
                + "color4=#539BF5\ncolor5=#B083F0\ncolor6=#39C5CF\ncolor7=#B7D7B7\n"
                + "color8=#4D6B4D\ncolor9=#FF7B72\ncolor10=#7CFF8E\ncolor11=#F2CC60\n"
                + "color12=#79C0FF\ncolor13=#D2A8FF\ncolor14=#56D4DD\ncolor15=#E6FFE6\n";
        FileOutputStream o = new FileOutputStream(f);
        try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
    }

    static void extract(Context ctx) throws IOException {
        File home = new File(ctx.getFilesDir(), "home");
        File dir = new File(home, "arabterm");
        File marker = new File(dir, ".version");
        if (marker.exists() && VERSION.equals(readText(marker).trim())) return;

        if (!dir.isDirectory() && !dir.mkdirs()) return;
        AssetManager am = ctx.getAssets();
        String[] names = am.list("arabterm");
        if (names == null) return;
        for (String n : names) {
            File out = new File(dir, n);
            InputStream in = am.open("arabterm/" + n);
            try { copy(in, new FileOutputStream(out)); } finally { in.close(); }
            out.setReadable(true, false);
            out.setExecutable(n.endsWith(".sh"), false);
        }

        File rc = new File(home, ".bashrc");
        String cur = rc.exists() ? readText(rc) : "";
        if (!cur.contains("arabterm/first-run.sh")) {
            FileOutputStream fo = new FileOutputStream(rc, true);
            try { fo.write(("\n# ArabTerm\n" + HOOK + "\n").getBytes("UTF-8")); } finally { fo.close(); }
        }
        FileOutputStream mo = new FileOutputStream(marker);
        try { mo.write(VERSION.getBytes("UTF-8")); } finally { mo.close(); }
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        try {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } finally { out.close(); }
    }

    private static String readText(File f) throws IOException {
        InputStream in = new java.io.FileInputStream(f);
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toString("UTF-8");
        } finally { in.close(); }
    }
}
