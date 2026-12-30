package org.oriel.app;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Programs that are known to work, installed with one tap. Each comes from its maker's own site, in the version that Newest
 * finds, or else in the one that is here; res/raw/get.cmd then installs it inside Windows, in a window the user sees.
 */
final class Programs {
    private static final class Program {
        final String id, name, address, file, exe, sha256;
        final int what;
        final int mb, needs;  // the download, and the space installing takes

        Program(String id, String name, int what, String file, String exe, int mb, int needs, String sha256, String address) {
            this.id = id;
            this.name = name;
            this.what = what;
            this.file = file;
            this.exe = exe;
            this.mb = mb;
            this.needs = needs;
            this.sha256 = sha256;
            this.address = address;
        }
    }

    private static final Program SEVEN_ZIP = new Program("7zip", "7-Zip", R.string.program_archives, SevenZip.FILE, SevenZip.EXE,
            2, 10, SevenZip.SHA256, SevenZip.ADDRESS);

    private static final Program[] BASICS = {
        new Program("chrome", "Google Chrome", R.string.program_browser, "chrome.msi", "Google/Chrome/Application/chrome.exe",
                171, 1500, null, "https://dl.google.com/dl/chrome/install/googlechromestandaloneenterprise_arm64.msi"),  // the newest: always another one
        new Program("vlc", "VLC", R.string.program_video, "vlc.7z", "VideoLAN/VLC/vlc.exe",
                34, 350, "4c448ca4995bafc4954a4c929bc7dad756eb0a234afc9d58946ad05b8fe51389", "https://download.videolan.org/pub/videolan/vlc/3.0.24/winarm64/vlc-3.0.24-winarm64.7z"),
        new Program("notepadpp", "Notepad++", R.string.program_text, "notepadpp.zip", "Notepad++/notepad++.exe",
                8, 60, "de0c5d1f15ccbdeac05421e1c282cb3d7e2da97bac674efa576d8ace04a5f20b", "https://github.com/notepad-plus-plus/notepad-plus-plus/releases/download/v8.9.9.1/npp.8.9.9.1.portable.arm64.zip"),
        SEVEN_ZIP,
    };

    private static final Program[] EVERYDAY = {
        new Program("everything", "Everything", R.string.program_find, "everything.zip", "Everything/Everything.exe",
                2, 10, "23dca1a64574bf30c9988bbaf5f1d201a0ec7ee9a15e12270ae92a52183cccc8", "https://www.voidtools.com/Everything-1.4.1.1032.ARM64.zip"),
    };

    private final PanelActivity a;
    private final File root;
    private volatile boolean cancelled;

    private Programs(PanelActivity a, File root) {
        this.a = a;
        this.root = root;
    }

    static void show(MainActivity a, File root) {
        new Programs(a, root).show();
    }

    /** The programs in a 32-bit installer. 7-Zip takes them out, and is asked for if it is not there. */
    static void unpack(PanelActivity a, File root, String installer) {
        Programs all = new Programs(a, root);
        Runnable go = () -> a.launch("pntshell.exe\tunpack\t" + installer);
        if (SevenZip.there(root)) go.run();
        else all.ask(SEVEN_ZIP, go);  // the shell installs what was downloaded (shell/files.cpp)
    }

    /** Whether it is one of these: who gets a program wants to find it. */
    static boolean isOne(String target) {
        String t = target.replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
        for (Program[] some : new Program[][] {BASICS, EVERYDAY})
            for (Program p : some) if (p != SEVEN_ZIP && t.endsWith("/program files/" + p.exe.toLowerCase(java.util.Locale.ROOT))) return true;
        return false;
    }

    private boolean has(Program p) {
        return new File(root, "Program Files/" + p.exe).isFile();
    }

    private void show() {
        List<CharSequence> rows = new ArrayList<>();
        List<Program> of = new ArrayList<>();  // null for a heading
        list(R.string.programs_basics, BASICS, rows, of);
        list(R.string.programs_everyday, EVERYDAY, rows, of);
        new AlertDialog.Builder(a).setTitle(R.string.bar_programs).setAdapter(new Rows(a, rows, of), (d, i) -> ask(of.get(i), null))
                .setNegativeButton(R.string.close, null).show();
    }

    private void list(int heading, Program[] programs, List<CharSequence> rows, List<Program> of) {
        rows.add(a.getString(heading));
        of.add(null);
        for (Program p : programs) {
            rows.add(MainActivity.twoLines(a.getString(p.what),
                    p.name + " \u00b7 " + (has(p) ? a.getString(R.string.program_there) : a.getString(R.string.program_size, p.mb))));
            of.add(p);
        }
    }

    /** What can be chosen, below headings that cannot. */
    private static final class Rows extends ArrayAdapter<CharSequence> {
        private final List<Program> of;

        Rows(Context ctx, List<CharSequence> rows, List<Program> of) {
            super(ctx, android.R.layout.select_dialog_item, rows);
            this.of = of;
        }

        @Override
        public boolean areAllItemsEnabled() {
            return false;
        }

        @Override
        public boolean isEnabled(int i) {
            return of.get(i) != null;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int i) {
            return isEnabled(i) ? 0 : 1;
        }

        @Override
        public View getView(int i, View old, ViewGroup parent) {
            TextView t = (TextView) super.getView(i, old, parent);
            if (old != null) return t;
            t.setTextSize(18);
            if (isEnabled(i)) return t;
            t.setTextAppearance(android.R.style.TextAppearance_DeviceDefault_Small);
            t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
            t.setMinHeight(0);
            t.setPadding(t.getPaddingLeft(), t.getPaddingLeft() / 2, t.getPaddingRight(), 0);
            t.setAccessibilityHeading(true);
            return t;
        }
    }

    private void ask(Program p, Runnable then) {
        String from = Newest.host(p.id, p.address);
        new AlertDialog.Builder(a).setTitle(p.name).setMessage(a.getString(R.string.program_about, from, p.mb, p.needs) + "\n\n" + a.getString(R.string.program_no_wizard))
                .setPositiveButton(has(p) ? R.string.program_again : R.string.program_get, (d, w) -> get(p, then))
                .setNegativeButton(R.string.cancel, null).show();
    }

    @SuppressWarnings("deprecation")
    private void get(Program p, Runnable then) {
        if (has(p) && isOpen(p)) {  // its files cannot be replaced then, and some would be gone
            new AlertDialog.Builder(a).setTitle(a.getString(R.string.program_close, p.name)).setMessage(R.string.program_close_about)
                    .setPositiveButton(R.string.net_retry, (d, w) -> get(p, then)).setNegativeButton(R.string.cancel, null).show();
            return;
        }
        if (root.getUsableSpace() < (p.needs + p.mb) * 1_000_000L) {
            fail(p, a.getString(R.string.program_space, p.needs + p.mb));
            return;
        }
        ProgressDialog shown = new ProgressDialog(a);
        shown.setTitle(p.name);
        shown.setMessage(a.getString(R.string.program_loading));
        shown.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        shown.setMax(p.mb);
        shown.setProgressNumberFormat("%1d / %2d MB");
        shown.setCancelable(false);
        shown.setButton(AlertDialog.BUTTON_NEGATIVE, a.getString(R.string.cancel), (d, w) -> cancelled = true);
        shown.show();
        cancelled = false;
        Flow flow = new Flow();
        android.os.Handler main = new android.os.Handler(a.getMainLooper());
        main.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (a.isDestroyed() || !shown.isShowing()) return;
                main.postDelayed(this, 1000);
                flow.look();
                Integer wrong = flow.problem(a);
                shown.setMessage(a.getString(wrong != null ? wrong : R.string.program_loading));
            }
        }, 1000);
        new Thread(() -> {
            String wrong = null, line = null;
            try {
                File to = new File(SevenZip.folder(a, root), p.file);
                String first = p == SEVEN_ZIP ? "" : SevenZip.first(a, root, (done, all) -> !cancelled);
                Newest.get(a, p.id, p.address, p.sha256, to, (done, all) -> {
                    flow.at(done);
                    if (all > 0) shown.setMax((int) (all >> 20));
                    shown.setProgress((int) (done >> 20));
                    return !cancelled;
                });
                line = first + SevenZip.install(p.id);
            } catch (IOException e) {
                wrong = String.valueOf(e.getMessage());
            }
            String why = wrong, run = line;
            a.runOnUiThread(() -> {
                if (a.isDestroyed()) {  // the desktop was left meanwhile; Windows may still run
                    if (cancelled || then != null) return;
                    if (run == null || !Session.get(a).running()) {
                        say(R.string.program_failed, p);
                        return;
                    }
                    android.app.Dialog told = begin(p);
                    Session.get(a).link().start(CMD + run);
                    follow(p, told);
                    return;
                }
                shown.dismiss();
                if (cancelled) return;
                if (why != null) {
                    new AlertDialog.Builder(a).setTitle(a.getString(R.string.program_failed, p.name)).setMessage(why)
                            .setPositiveButton(R.string.net_retry, (d, w) -> get(p, then))
                            .setNegativeButton(R.string.close, null).show();
                    return;
                }
                if (then != null) then.run();
                else {
                    android.app.Dialog told = begin(p);
                    a.launch(CMD + run);
                    follow(p, told);
                }
            });
        }, "pocketnt-program").start();
    }

    // ---- How the installation goes ----

    private static final String CMD = "C:\\Windows\\System32\\cmd.exe\t/c\t";
    private static final int STARTING = 20, LONGEST = 15 * 60;  // seconds: until Windows runs, and until something must be wrong

    private File mark(Program p, String how) {
        return new File(root, "ProgramData/PocketNT/" + p.id + "." + how);
    }

    private static boolean isOpen(Session session, Program p) {
        String exe = p == SEVEN_ZIP ? "7zFM.exe" : p.exe.substring(p.exe.lastIndexOf('/') + 1);
        for (Session.Window w : session.windows()) if (w.file().equalsIgnoreCase(exe)) return true;
        return false;
    }

    private boolean isOpen(Program p) {
        Session session = Session.get(a);
        return session.running() && isOpen(session, p);
    }

    /** What shows that it is being installed, null if that was only said. */
    @SuppressWarnings("deprecation")
    private android.app.Dialog begin(Program p) {
        mark(p, "done").delete();
        mark(p, "failed").delete();
        if (a.isDestroyed() || a.isFinishing() || !a.isShown()) {
            say(R.string.program_installing, p);
            return null;
        }
        ProgressDialog d = new ProgressDialog(a);
        d.setTitle(p.name);
        d.setMessage(a.getString(R.string.program_installing, p.name));
        d.setIndeterminate(true);
        d.setCanceledOnTouchOutside(false);
        d.setButton(AlertDialog.BUTTON_NEGATIVE, a.getString(R.string.program_hide), (x, w) -> { });
        d.show();
        return d;
    }

    /** A line that is seen from anywhere, also when the desktop is not in front. */
    private void say(int what, Program p) {
        Context app = a.getApplicationContext();
        android.widget.Toast.makeText(app, app.getString(what, p.name), android.widget.Toast.LENGTH_LONG).show();
    }

    /** Starts it as its icon does (get.cmd): 7-Zip has a window in another file, and Chrome is told to leave out its first page. */
    private void open(Program p) {
        String exe = "C:\\Program Files\\" + p.exe.replace('/', '\\');
        if (p == SEVEN_ZIP) exe = exe.replace("7z.exe", "7zFM.exe");
        a.launch(p.id.equals("chrome") ? exe + "\t--no-first-run\t--no-default-browser-check" : exe);
    }

    /** get.cmd has no window: what a program that is started from here writes goes nowhere. So the app says when it is done, or did not work. */
    private void follow(Program p, android.app.Dialog told) {
        Context app = a.getApplicationContext();
        android.os.Handler main = new android.os.Handler(app.getMainLooper());
        main.postDelayed(new Runnable() {
            private int seconds;

            private void gone() {
                if (told != null && told.isShowing() && !a.isDestroyed()) told.dismiss();
            }

            @Override
            public void run() {
                boolean done = mark(p, "done").isFile(), failed = mark(p, "failed").isFile();
                if (!done && !failed) {
                    seconds++;
                    boolean ended = !Session.get(app).running() && seconds > STARTING;
                    if (!ended && seconds < LONGEST) {
                        main.postDelayed(this, 1000);
                        return;
                    }
                    gone();
                    say(ended ? R.string.program_failed : R.string.program_slow, p);  // ended: Windows was closed over it
                    return;
                }
                gone();
                boolean there = done && has(p);
                if (there) Session.get(app).listPrograms();
                if (a.isDestroyed() || a.isFinishing() || !a.isShown()) {
                    say(there ? R.string.program_ready : R.string.program_failed, p);
                    return;
                }
                AlertDialog.Builder b = new AlertDialog.Builder(a).setNegativeButton(R.string.close, null);
                if (there) b.setTitle(a.getString(R.string.program_ready, p.name)).setMessage(R.string.program_ready_about)
                        .setPositiveButton(R.string.program_open, (d, w) -> open(p));
                else b.setTitle(a.getString(R.string.program_failed, p.name)).setMessage(a.getString(R.string.program_not_ready, p.name))
                        .setPositiveButton(R.string.net_retry, (d, w) -> get(p, null));
                b.show();
            }
        }, 1000);
    }

    private void fail(Program p, String why) {
        new AlertDialog.Builder(a).setTitle(a.getString(R.string.program_failed, p.name)).setMessage(why)
                .setPositiveButton(R.string.close, null).show();
    }
}
