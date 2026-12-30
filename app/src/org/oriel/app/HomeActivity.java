package org.oriel.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The home screen: whether Windows runs, what is open in it, how this phone is for it, how the last sessions went, and
 * the settings. The desktop is {@link MainActivity}, which it opens; Windows goes on while either is in front.
 */
public final class HomeActivity extends Activity {
    private enum Page {
        HOME(R.string.nav_home, R.drawable.ic_menu_home), SESSIONS(R.string.nav_sessions, R.drawable.ic_menu_log),
        SETTINGS(R.string.nav_settings, R.drawable.ic_menu_features);

        final int name, icon;

        Page(int name, int icon) {
            this.name = name;
            this.icon = icon;
        }
    }

    static final String OPEN_AT_ONCE = "open the desktop";
    private static final int EXPORT = 1, IMPORT = 2, PERMISSION = 3;
    private static final int WIDE = 600, WIDEST = 720;  // dp: from when on the pages are beside the content, and how wide that gets
    private static final int MOST_WINDOWS = 6, MOST_PROGRAMS = 8, LOG_BYTES = 1 << 18;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Ui ui;
    private Session session;
    private Page page = Page.HOME;
    private boolean log;           // over the sessions
    private FrameLayout content;
    private LinearLayout nav;

    // What the page shows was made from this, so that it is only made again when something is different.
    private JSONObject health;
    private long free = -1, taken = -1, usualStart;
    private List<WindowsApps.App> programs = new ArrayList<>();
    private long programsOf = -1;
    private boolean looking, allChecks;
    private String shown = "";
    private OrielView window;
    private TextView state, about;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Older.themed(base));
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Report.keepCrashes(getApplicationContext());
        ui = new Ui(this);
        session = Session.get(this);
        session.kernel.tidy();
        if (saved != null) {
            page = Page.values()[saved.getInt("page")];
            log = saved.getBoolean("log");
        }
        make();
        // Android 16 and later ask only those who registered, and close the others.
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        // Who wants the desktop at once gets it, but not when coming back from there.
        boolean launched = Intent.ACTION_MAIN.equals(getIntent().getAction()) && getIntent().hasCategory(Intent.CATEGORY_LAUNCHER);
        if (saved == null && launched && session.kernel.installed() && prefs().getBoolean(OPEN_AT_ONCE, false)) toDesktop();
        if (Kernel.unfit(this) == null) Gpu.ask(this, this::look);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page.ordinal());
        out.putBoolean("log", log);
    }

    @Override
    protected void onResume() {
        super.onResume();
        look();
        tick.run();
        if (session.kernel.installed()) Updates.look(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacks(tick);
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        make();
    }

    @Override
    public void onBackPressed() {
        if (log) {
            log = false;
            show(true);
        } else if (page != Page.HOME) {
            go(Page.HOME);
        } else if (session.running()) {
            moveTaskToBack(true);
        } else {
            finish();
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("app", MODE_PRIVATE);
    }

    // ---- The frame ----

    /** On a phone the pages are at the bottom, where a thumb is; on something wider, at the side. */
    private void make() {
        boolean wide = getResources().getConfiguration().screenWidthDp >= WIDE;
        LinearLayout whole = new LinearLayout(this);
        whole.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        whole.setBackgroundColor(getColor(R.color.back));
        content = new FrameLayout(this);
        nav = new LinearLayout(this);
        nav.setBackgroundColor(getColor(R.color.nav));
        nav.setOrientation(wide ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        nav.setPadding(ui.dp(8), ui.dp(wide ? 16 : 6), ui.dp(8), ui.dp(6));
        if (wide) {
            whole.addView(nav, new LinearLayout.LayoutParams(ui.dp(96), -1));
            whole.addView(content, new LinearLayout.LayoutParams(0, -1, 1));
        } else {
            whole.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
            whole.addView(ui.line());
            whole.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        }
        whole.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = Older.covered(in);
            boolean rtl = v.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            if (wide) {
                nav.setPadding(ui.dp(8) + (rtl ? 0 : i.left), ui.dp(16) + i.top, ui.dp(8) + (rtl ? i.right : 0), i.bottom);
                nav.getLayoutParams().width = ui.dp(96) + (rtl ? i.right : i.left);
                content.setPadding(rtl ? i.left : 0, i.top, rtl ? 0 : i.right, i.bottom);
            } else {
                content.setPadding(i.left, i.top, i.right, 0);
                nav.setPadding(ui.dp(8) + i.left, ui.dp(6), ui.dp(8) + i.right, ui.dp(6) + i.bottom);
            }
            nav.requestLayout();
            return Older.consumed(in);
        });
        setContentView(whole);
        Older.colourBars(getWindow(), dark());
        show(false);
    }

    private boolean dark() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private void go(Page to) {
        if (to == page && !log) return;
        page = to;
        log = false;
        show(true);
    }

    private void fillNav() {
        nav.removeAllViews();
        boolean wide = nav.getOrientation() == LinearLayout.VERTICAL;
        for (Page p : Page.values()) {
            boolean here = p == page;
            LinearLayout one = ui.column();
            one.setGravity(Gravity.CENTER);
            one.setMinimumHeight(ui.dp(56));
            one.setPadding(0, ui.dp(6), 0, ui.dp(6));
            ImageView i = ui.icon(p.icon, here ? R.color.accent : R.color.faint, 24);
            one.addView(i);
            TextView t = ui.strong(getString(p.name), 12, here ? R.color.accent : R.color.faint);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, ui.dp(4), 0, 0);
            one.addView(t);
            one.setBackground(ui.touched(null, 8));
            one.setFocusable(true);
            one.setSelected(here);
            one.setOnClickListener(v -> go(p));
            nav.addView(one, wide ? new LinearLayout.LayoutParams(-1, -2) : Ui.grow());
        }
    }

    private void show(boolean soft) {
        fillNav();
        window = null;
        state = about = null;
        View v = log ? logPage() : page == Page.HOME ? home() : page == Page.SESSIONS ? sessions() : settings();
        shown = signature();
        if (soft) {
            Ui.change(content, v);
        } else {
            int at = content.getChildAt(0) instanceof ScrollView ? content.getChildAt(0).getScrollY() : 0;
            content.removeAllViews();
            content.addView(v);
            if (at > 0) v.post(() -> v.setScrollY(at));
        }
        matchState();
    }

    /** A page that scrolls, no wider than is good to read. */
    private ScrollView scrolling(LinearLayout all) {
        all.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(32));
        FrameLayout middle = new FrameLayout(this);
        int width = getResources().getConfiguration().screenWidthDp;
        if (width >= WIDE) width -= 96;
        middle.addView(all, new FrameLayout.LayoutParams(width > WIDEST ? ui.dp(WIDEST) : -1, -2, Gravity.CENTER_HORIZONTAL));
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(middle);
        return s;
    }

    private TextView title(CharSequence s) {
        TextView t = ui.strong(s, 26, R.color.ink);
        t.setPadding(ui.dp(4), ui.dp(16), ui.dp(4), ui.dp(16));
        t.setAccessibilityHeading(true);
        return t;
    }

    // ---- What there is to show ----

    /** Once a second while somebody looks: whether Windows runs, and since when. */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            main.postDelayed(this, 1000);
            if (!signature().equals(shown)) show(false);
            else matchState();
        }
    };

    private OrielView.State now() {
        if (!session.running()) return OrielView.State.OFF;
        if (session.sleep.asleep()) return OrielView.State.ASLEEP;
        return session.kernel.desktopSeen() ? OrielView.State.ON : OrielView.State.STARTING;
    }

    /** What the parts of the page depend on that come and go. */
    private String signature() {
        StringBuilder b = new StringBuilder().append(page).append(log).append(now()).append(session.kernel.installed()).append(allChecks);
        if (page != Page.HOME || log) return b.toString();
        for (Session.Window w : session.windows()) b.append(w.hwnd).append(w.title).append(w.icon != null);
        return b.append(health).append(programsOf).append(free >> 26).append(taken >> 26).toString();
    }

    /** How the phone is, and which programs there are. What takes its time is done elsewhere. */
    private void look() {
        if (looking) return;
        looking = true;
        new Thread(() -> {
            JSONObject nowHealth = Home.health(this, session.kernel), history = Core.history(this);
            long nowFree = Home.free(this), nowTaken = Home.taken(this);
            long of = WindowsApps.file(this).lastModified();
            List<WindowsApps.App> all = of == programsOf ? null : WindowsApps.read(WindowsApps.file(this));
            main.post(() -> {
                looking = false;
                health = nowHealth;
                usualStart = history == null ? 0 : history.optLong("usual_start_ms");
                free = nowFree;
                taken = nowTaken;
                if (all != null) {
                    programs = all;
                    programsOf = of;
                }
                if (!isDestroyed() && content != null && !signature().equals(shown)) show(false);
            });
        }, "oriel-look").start();
    }

    private void matchState() {
        if (window == null) return;
        OrielView.State s = now();
        window.show(s);
        boolean there = session.kernel.installed();
        String title = getString(!there ? R.string.state_none : s == OrielView.State.OFF ? R.string.state_off : s == OrielView.State.ASLEEP
                ? R.string.state_asleep : s == OrielView.State.ON ? R.string.state_on : R.string.state_starting);
        if (!title.contentEquals(state.getText())) state.setText(title);
        String more;
        if (!there) more = getString(R.string.state_none_about);
        else if (s == OrielView.State.OFF) {
            more = usualStart > 0 ? getString(R.string.state_off_usual, getString(R.string.span_seconds, Math.max(1, Math.round(usualStart / 1000f)))) : getString(R.string.state_off_about);
        } else if (s == OrielView.State.STARTING) more = getString(R.string.state_starting_about);
        else {
            int n = session.windows().size();
            String since = getString(R.string.state_since, Home.span(this, session.kernel.age() / 60000 * 60));
            if (session.kernel.age() < 60000) since = getString(R.string.state_just);
            if (s == OrielView.State.ASLEEP) since = getString(R.string.state_paused);
            more = n == 0 ? since : since + ", " + getResources().getQuantityString(R.plurals.state_windows, n, n);
        }
        if (!more.contentEquals(about.getText())) about.setText(more);
    }

    // ---- Home ----

    private View home() {
        LinearLayout all = ui.column();
        all.addView(title(getString(R.string.app_name)));
        all.addView(hero());
        View last = lastEnd();
        if (last != null) all.addView(last, ui.wide(12));

        boolean installed = session.kernel.installed();
        List<Session.Window> open = session.running() ? session.windows() : new ArrayList<>();
        if (!open.isEmpty()) {
            all.addView(ui.heading(R.string.home_open));
            LinearLayout card = ui.card();
            for (int i = open.size() - 1, n = 0; i >= 0 && n < MOST_WINDOWS; i--, n++) {
                Session.Window w = open.get(i);
                if (n > 0) card.addView(ui.line());
                String name = w.title.isEmpty() ? w.file() : w.title;
                card.addView(ui.item(picture(w), name, w.title.isEmpty() ? null : w.file(), null, () -> {
                    if (session.running()) session.bringUp(this, w.hwnd);
                }));
            }
            all.addView(card);
        }
        if (installed) {
            all.addView(ui.heading(R.string.home_programs));
            all.addView(programs());
        }
        if (health != null) {
            all.addView(ui.heading(R.string.home_phone));
            all.addView(checks());
        }
        if (installed && free >= 0) {
            all.addView(ui.heading(R.string.home_storage));
            all.addView(storage());
        }
        return scrolling(all);
    }

    private View hero() {
        boolean wide = getResources().getConfiguration().screenWidthDp >= WIDE;
        LinearLayout card = ui.card();
        window = new OrielView(this);
        LinearLayout words = ui.column();
        state = ui.strong("", 22, R.color.ink);
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        about = ui.text("", 15, R.color.faint);
        about.setPadding(0, ui.dp(4), 0, ui.dp(20));
        words.addView(state);
        words.addView(about);

        OrielView.State s = now();
        boolean installed = session.kernel.installed();
        LinearLayout buttons = ui.row();
        if (!installed) {
            TextView b = ui.button(getString(R.string.do_setup), Ui.Kind.MAIN, this::toDesktop);
            if (hopeless()) {  // why is below; room can be made, and Setup says how much
                b.setEnabled(false);
                b.setAlpha(.45f);
            }
            buttons.addView(b, Ui.grow());
        } else if (s == OrielView.State.OFF) {
            buttons.addView(ui.button(getString(R.string.do_start), Ui.Kind.MAIN, this::toDesktop), Ui.grow());
        } else {
            buttons.addView(ui.button(getString(s == OrielView.State.ASLEEP ? R.string.sleep_resume : R.string.do_open), Ui.Kind.MAIN, this::toDesktop), Ui.grow());
            if (s == OrielView.State.ON) add(buttons, ui.button(getString(R.string.sleep_label), Ui.Kind.OTHER, () -> {
                session.sleep.request();
                show(false);
            }));
            add(buttons, ui.button(getString(R.string.do_stop), Ui.Kind.OTHER, this::askToStop));
        }
        words.addView(buttons);

        if (wide) {
            LinearLayout both = ui.row();
            both.setPadding(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(24));
            both.addView(window, new LinearLayout.LayoutParams(ui.dp(190), ui.dp(156)));
            LinearLayout.LayoutParams p = Ui.grow();
            p.setMarginStart(ui.dp(24));
            both.addView(words, p);
            card.addView(both);
        } else {
            words.setPadding(ui.dp(20), ui.dp(12), ui.dp(20), ui.dp(20));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, ui.dp(168));
            p.topMargin = ui.dp(20);
            card.addView(window, p);
            card.addView(words);
        }
        return card;
    }

    /** Whether this phone cannot run Windows, whatever the user does. */
    private boolean hopeless() {
        JSONArray all = health == null ? null : health.optJSONArray("checks");
        for (int i = 0; all != null && i < all.length(); i++) {
            JSONObject c = all.optJSONObject(i);
            if (c.optString("id").equals("system") && c.optString("level").equals("error")) return true;
        }
        return false;
    }

    private void add(LinearLayout to, View v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMarginStart(ui.dp(8));
        to.addView(v, p);
    }

    /** What went wrong the last time, with what helps, until the next session. */
    private View lastEnd() {
        if (session.running()) return null;
        JSONObject d = session.kernel.diagnosis();
        if (d == null || d.optString("level").equals("ok")) return null;
        LinearLayout card = ui.card();
        card.setPadding(0, 0, 0, ui.dp(8));
        card.addView(ui.item(ui.icon(Ui.levelIcon(d.optString("level")), Ui.levelColour(d.optString("level")), 24), getString(R.string.lost_title),
                session.kernel.why(), null, null));
        LinearLayout does = ui.row();
        does.setPadding(ui.dp(44), 0, ui.dp(8), 0);
        JSONArray actions = d.optJSONArray("actions");
        int n = 0;
        for (int i = 0; actions != null && i < actions.length() && n < 2; i++) {
            String a = actions.optString(i);
            int name = actionName(a);
            if (name == 0) continue;
            does.addView(ui.button(getString(name), Ui.Kind.QUIET, () -> act(a)));
            n++;
        }
        card.addView(does);
        return card;
    }

    private View programs() {
        LinearLayout card = ui.card();
        if (programs.isEmpty()) {
            card.addView(ui.item(ui.icon(R.drawable.ic_menu_programs, R.color.faint, 24), getString(R.string.programs_none), getString(R.string.apps_none), null, null));
        } else {
            List<WindowsApps.App> first = new ArrayList<>();
            for (WindowsApps.App a : programs) if (a.pinned > 0) first.add(a);
            first.sort((x, y) -> Integer.compare(x.pinned, y.pinned));
            for (WindowsApps.App a : programs) if (a.pinned == 0 && Programs.isOne(a.target)) first.add(a);
            for (WindowsApps.App a : programs) if (a.pinned == 0 && !Programs.isOne(a.target) && first.size() < MOST_PROGRAMS) first.add(a);
            int columns = getResources().getConfiguration().screenWidthDp >= WIDE ? 8 : 4;
            LinearLayout grid = ui.column();
            grid.setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(8));
            LinearLayout line = null;
            for (int i = 0; i < Math.min(first.size(), MOST_PROGRAMS); i++) {
                if (i % columns == 0) grid.addView(line = ui.row());
                line.addView(program(first.get(i)), Ui.grow());
            }
            for (int i = Math.min(first.size(), MOST_PROGRAMS); i % columns != 0; i++) line.addView(new View(this), Ui.grow());
            card.addView(grid);
        }
        card.addView(ui.line());
        card.addView(ui.item(ui.icon(R.drawable.ic_search, R.color.ink, 22), getString(R.string.programs_all), null, null,
                () -> startActivity(new Intent(this, AppsActivity.class))));
        card.addView(ui.line());
        card.addView(ui.item(ui.icon(R.drawable.ic_menu_update, R.color.ink, 22), getString(R.string.bar_programs), getString(R.string.programs_get_about), null,
                () -> desktopFor(MainActivity.Wish.PROGRAMS)));
        return card;
    }

    private View program(WindowsApps.App a) {
        LinearLayout one = ui.column();
        one.setGravity(Gravity.CENTER_HORIZONTAL);
        one.setPadding(ui.dp(4), ui.dp(10), ui.dp(4), ui.dp(10));
        ImageView i = new ImageView(this);
        if (a.icon != null) i.setImageBitmap(a.icon);
        else i.setImageDrawable(getDrawable(R.drawable.ic_menu_window));
        if (a.icon == null) i.setImageTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.faint)));
        one.addView(i, new LinearLayout.LayoutParams(ui.dp(40), ui.dp(40)));
        TextView t = ui.text(a.name, 12, R.color.ink);
        t.setGravity(Gravity.CENTER);
        t.setLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(0, ui.dp(8), 0, 0);
        one.addView(t);
        one.setBackground(ui.touched(null, 8));
        one.setFocusable(true);
        one.setContentDescription(a.name);
        one.setOnClickListener(v -> startActivity(ProgramActivity.starter(this, a)));
        return one;
    }

    /** Not every window has an icon to tell: File Explorer's has none. */
    private View picture(Session.Window w) {
        Bitmap icon = w.icon;
        if (icon == null) return ui.icon(w.file().equalsIgnoreCase("explorer.exe") ? R.drawable.ic_menu_storage : R.drawable.ic_menu_window, R.color.faint, 24);
        ImageView v = new ImageView(this);
        v.setImageBitmap(icon);
        v.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(24), ui.dp(24)));
        return v;
    }

    /** What needs a look comes first; what is fine is one line until somebody wants to see it. */
    private View checks() {
        LinearLayout card = ui.card();
        JSONArray all = health.optJSONArray("checks");
        int fine = 0;
        for (int i = 0; all != null && i < all.length(); i++) {
            JSONObject c = all.optJSONObject(i);
            String level = c.optString("level"), action = c.optString("action");
            if (level.equals("ok")) fine++;
            if (level.equals("ok") && !allChecks) continue;
            if (card.getChildCount() > 0) card.addView(ui.line());
            int name = actionName(action);
            card.addView(ui.item(ui.icon(Ui.levelIcon(level), Ui.levelColour(level), 24), getString(Home.title(c.optString("id"))),
                    Home.about(this, c.optString("id"), c.optString("state"), c.optLong("value")),
                    name == 0 ? null : ui.button(getString(name), Ui.Kind.QUIET, () -> act(action)), null));
        }
        if (fine > 0) {
            if (card.getChildCount() > 0) card.addView(ui.line());
            card.addView(allChecks ? ui.item(null, getString(R.string.checks_less), null, null, () -> showChecks(false))
                    : ui.item(ui.icon(Ui.levelIcon("ok"), Ui.levelColour("ok"), 24), getResources().getQuantityString(R.plurals.checks_fine, fine, fine), null, null,
                    () -> showChecks(true)));
        }
        return card;
    }

    private void showChecks(boolean on) {
        allChecks = on;
        show(false);
    }

    private View storage() {
        LinearLayout card = ui.card();
        LinearLayout in = ui.column();
        in.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(12));
        if (taken > 0) {
            LinearLayout bar = ui.row();
            bar.setClipToOutline(true);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(getColor(R.color.button));
            g.setCornerRadius(ui.dp(4));
            bar.setBackground(g);
            View used = new View(this);
            used.setBackgroundColor(getColor(R.color.accent));
            bar.addView(used, new LinearLayout.LayoutParams(0, -1, taken));
            bar.addView(new View(this), new LinearLayout.LayoutParams(0, -1, Math.max(1, free)));
            bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            in.addView(bar, new LinearLayout.LayoutParams(-1, ui.dp(8)));
        }
        LinearLayout words = ui.row();
        words.setPadding(0, ui.dp(12), 0, 0);
        if (taken > 0) words.addView(ui.text(getString(R.string.storage_taken, Formatter.formatShortFileSize(this, taken)), 14, R.color.ink), Ui.grow());
        words.addView(ui.text(getString(R.string.storage_free, Formatter.formatShortFileSize(this, free)), 14, R.color.faint));
        in.addView(words);
        card.addView(in);
        card.addView(ui.line());
        card.addView(ui.item(ui.icon(R.drawable.ic_menu_clean, R.color.ink, 22), getString(R.string.bar_clean), getString(R.string.clean_short), null,
                this::cleanUp));
        return card;
    }

    // ---- What helps ----

    private int actionName(String action) {
        switch (action) {
            case "free_space": return session.kernel.installed() ? R.string.fix_space : R.string.fix_settings;
            case "phantom": return R.string.kept_what;
            case "battery": case "notifications": return R.string.fix_settings;
            case "files": return R.string.storage_allow;
            case "gpu_on": return R.string.fix_gpu_on;
            case "gpu_off": return R.string.fix_gpu_off;
            case "report": return R.string.fix_report;
            default: return 0;
        }
    }

    private void act(String action) {
        switch (action) {
            case "free_space":
                if (session.kernel.installed()) cleanUp();
                else open(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
                break;
            case "phantom": Kept.show(this); break;
            case "battery":
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
                break;
            case "notifications":
                if (Build.VERSION.SDK_INT >= 33 && !prefs().getBoolean("asked for notifications", false)) {
                    prefs().edit().putBoolean("asked for notifications", true).apply();
                    requestPermissions(new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, PERMISSION);
                } else {
                    open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
                }
                break;
            case "files":
                if (!Older.askForFiles(this))
                    open(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", getPackageName(), null)));
                break;
            case "gpu_on": case "gpu_off":
                Gpu.want(this, action.equals("gpu_on"));
                Toast.makeText(this, R.string.gpu_next_start, Toast.LENGTH_LONG).show();
                look();
                break;
            case "report": Report.show(this); break;
            default: break;
        }
    }

    private void cleanUp() {
        Cleanup.show(this, () -> {
            session.closeDesktop();
            look();
        });
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.fix_no_page, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] names, int[] results) {
        super.onRequestPermissionsResult(request, names, results);
        look();
    }

    private void toDesktop() {
        startActivity(new Intent(this, MainActivity.class));
    }

    private void desktopFor(MainActivity.Wish wish) {
        MainActivity.wish = wish;
        toDesktop();
    }

    private void askToStop() {
        new AlertDialog.Builder(this).setTitle(R.string.stop_title).setMessage(R.string.stop_about)
                .setPositiveButton(R.string.do_stop, (d, w) -> {
                    session.stop();
                    session.closeDesktop();
                    show(false);
                    look();
                }).setNegativeButton(R.string.cancel, null).show();
    }

    // ---- Sessions ----

    private View sessions() {
        LinearLayout all = ui.column();
        all.addView(title(getString(R.string.nav_sessions)));
        JSONObject h = Core.history(this);
        JSONArray list = h == null ? null : h.optJSONArray("sessions");
        if (list == null || list.length() == 0) {
            LinearLayout card = ui.card();
            card.addView(ui.item(ui.icon(R.drawable.ic_menu_log, R.color.faint, 24), getString(R.string.sessions_none),
                    getString(Core.there() ? R.string.sessions_none_about : R.string.sessions_no_core), null, null));
            all.addView(card);
        } else {
            LinearLayout facts = ui.row();
            fact(facts, String.valueOf(h.optLong("total")), R.string.fact_sessions);
            long usual = h.optLong("usual_start_ms");
            fact(facts, usual > 0 ? getString(R.string.span_seconds, Math.max(1, Math.round(usual / 1000f))) : "–", R.string.fact_start);
            fact(facts, String.valueOf(h.optLong("kills_week") + h.optLong("crashes_week")), R.string.fact_stops);
            all.addView(facts);
            LinearLayout card = ui.card();
            for (int i = 0; i < list.length(); i++) {
                JSONObject s = list.optJSONObject(i);
                String cause = s.optString("cause");
                if (i > 0) card.addView(ui.line());
                String level = Home.level(cause);
                card.addView(ui.item(ui.icon(Ui.levelIcon(level), Ui.levelColour(level), 24), getString(Home.cause(cause)),
                        when(s.optLong("at") * 1000),
                        ui.text(Home.span(this, s.optLong("ran_s")), 14, R.color.faint), null));
            }
            all.addView(card, ui.wide(12));
        }
        all.addView(ui.heading(R.string.sessions_more));
        LinearLayout more = ui.card();
        more.addView(ui.item(ui.icon(R.drawable.ic_menu_log, R.color.ink, 22), getString(R.string.bar_log), getString(R.string.log_short), null, () -> {
            log = true;
            show(true);
        }));
        more.addView(ui.line());
        more.addView(ui.item(ui.icon(R.drawable.ic_menu_help, R.color.ink, 22), getString(R.string.help_report), getString(R.string.report_short), null, () -> Report.show(this)));
        if (list != null && list.length() > 0) {
            more.addView(ui.line());
            more.addView(ui.item(ui.icon(R.drawable.ic_menu_clean, R.color.ink, 22), getString(R.string.sessions_forget), null, null, () ->
                    new AlertDialog.Builder(this).setMessage(R.string.sessions_forget_about).setPositiveButton(R.string.sessions_forget, (d, w) -> {
                        Core.forget(this);
                        show(false);
                    }).setNegativeButton(R.string.cancel, null).show()));
        }
        all.addView(more);
        return scrolling(all);
    }

    private CharSequence when(long at) {
        long ago = System.currentTimeMillis() - at;
        return ago >= 0 && ago < DateUtils.MINUTE_IN_MILLIS ? getString(R.string.session_now)
                : DateUtils.getRelativeDateTimeString(this, at, DateUtils.MINUTE_IN_MILLIS, DateUtils.WEEK_IN_MILLIS, 0);
    }

    private void fact(LinearLayout to, String number, int what) {
        LinearLayout card = ui.card();
        card.setPadding(ui.dp(16), ui.dp(14), ui.dp(12), ui.dp(14));
        card.addView(ui.strong(number, 22, R.color.ink));
        TextView t = ui.text(getString(what), 13, R.color.faint);
        t.setLines(2);
        card.addView(t);
        LinearLayout.LayoutParams p = Ui.grow();
        if (to.getChildCount() > 0) p.setMarginStart(ui.dp(8));
        to.addView(card, p);
    }

    // ---- The log ----

    private boolean onlyKeys = true;

    private View logPage() {
        LinearLayout all = ui.column();
        LinearLayout head = ui.row();
        head.setPadding(ui.dp(8), ui.dp(8), ui.dp(16), ui.dp(8));
        TextView back = ui.button(getString(R.string.back), Ui.Kind.QUIET, this::onBackPressed);
        head.addView(back);
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        head.addView(ui.segments(new int[] {R.string.log_keys, R.string.log_all}, onlyKeys ? 0 : 1, i -> {
            onlyKeys = i == 0;
            show(false);
        }), new LinearLayout.LayoutParams(ui.dp(220), -2));
        all.addView(head);
        all.addView(ui.line());
        List<String> lines = new ArrayList<>();
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setPadding(0, ui.dp(8), 0, ui.dp(8));
        list.setClipToPadding(false);
        list.setFastScrollEnabled(true);
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return lines.size();
            }

            @Override
            public Object getItem(int i) {
                return lines.get(i);
            }

            @Override
            public long getItemId(int i) {
                return i;
            }

            @Override
            public boolean isEnabled(int i) {
                return false;
            }

            @Override
            public View getView(int i, View old, ViewGroup parent) {
                TextView t = old instanceof TextView ? (TextView) old : ui.text("", 11, R.color.ink);
                t.setTypeface(Typeface.MONOSPACE);
                t.setPadding(ui.dp(16), ui.dp(2), ui.dp(16), ui.dp(2));
                t.setText(lines.get(i));
                return t;
            }
        };
        list.setAdapter(adapter);
        FrameLayout middle = new FrameLayout(this);
        middle.addView(list);
        TextView none = ui.text(getString(R.string.log_loading), 15, R.color.faint);
        none.setGravity(Gravity.CENTER);
        middle.addView(none, new FrameLayout.LayoutParams(-1, -1));
        all.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
        boolean keys = onlyKeys;
        new Thread(() -> {
            List<String> read = readLog(keys);
            main.post(() -> {
                lines.addAll(read);
                adapter.notifyDataSetChanged();
                none.setText(R.string.log_nothing);
                none.setVisibility(read.isEmpty() ? View.VISIBLE : View.GONE);
                list.setSelection(Math.max(0, read.size() - 1));
            });
        }, "oriel-log").start();
        return all;
    }

    /** The end of the last session's log; the whole of it goes into a report. */
    private List<String> readLog(boolean keys) {
        List<String> all = new ArrayList<>();
        try (RandomAccessFile in = new RandomAccessFile(session.kernel.log(), "r")) {
            long from = Math.max(0, in.length() - LOG_BYTES);
            byte[] b = new byte[(int) (in.length() - from)];
            in.seek(from);
            in.readFully(b);
            String[] lines = Report.clean(new String(b, StandardCharsets.UTF_8)).split("\n");
            for (int i = from > 0 ? 1 : 0; i < lines.length; i++)
                if (!lines[i].isEmpty() && (!keys || Report.isKeyLine(lines[i]))) all.add(lines[i]);
        } catch (IOException e) {
            // none yet
        }
        return all;
    }

    // ---- Settings ----

    private View settings() {
        LinearLayout all = ui.column();
        all.addView(title(getString(R.string.nav_settings)));

        all.addView(ui.heading(R.string.set_look));
        LinearLayout look = ui.card();
        look.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        look.addView(ui.segments(new int[] {R.string.theme_android, R.string.theme_light, R.string.theme_dark}, prefs().getInt("theme", 0), i -> {
            prefs().edit().putInt("theme", i).apply();
            show(false);
            Older.theme(this, i);
        }));
        all.addView(look);

        all.addView(ui.heading(R.string.set_windows));
        LinearLayout windows = ui.card();
        boolean installed = session.kernel.installed();
        if (installed) {
            windows.addView(ui.item(ui.icon(R.drawable.ic_menu_display, R.color.ink, 22), getString(R.string.bar_display), getString(R.string.set_display_about), null,
                    () -> desktopFor(MainActivity.Wish.DISPLAY)));
            windows.addView(ui.line());
            windows.addView(ui.item(ui.icon(R.drawable.ic_menu_features, R.color.ink, 22), getString(R.string.bar_features), getString(R.string.set_features_about), null,
                    () -> desktopFor(MainActivity.Wish.FEATURES)));
            windows.addView(ui.line());
        }
        windows.addView(ui.toggle(R.drawable.ic_desktop, R.string.set_at_once, R.string.set_at_once_about, prefs().getBoolean(OPEN_AT_ONCE, false),
                on -> prefs().edit().putBoolean(OPEN_AT_ONCE, on).apply()));
        windows.addView(ui.line());
        windows.addView(ui.toggle(R.drawable.ic_menu_awake, R.string.bar_awake, 0, prefs().getBoolean("keep the screen on", false), session::wantAwake));
        windows.addView(ui.line());
        windows.addView(ui.item(ui.icon(R.drawable.ic_menu_sleep, R.color.ink, 22), getString(R.string.sleep_title), session.sleep.when(this), null,
                () -> session.sleep.choose(this, () -> show(false))));
        if (Gpu.known() && Gpu.fits()) {
            windows.addView(ui.line());
            windows.addView(ui.toggle(R.drawable.ic_menu_chip, R.string.set_gpu, R.string.set_gpu_about, !Gpu.unwanted(this), on -> {
                Gpu.want(this, on);
                Toast.makeText(this, R.string.gpu_next_start, Toast.LENGTH_LONG).show();
                look();
            }));
        }
        all.addView(windows);

        all.addView(ui.heading(R.string.set_keep));
        LinearLayout keep = ui.card();
        if (Core.there()) {
            keep.addView(ui.item(ui.icon(R.drawable.ic_menu_storage, R.color.ink, 22), getString(R.string.set_export), getString(R.string.set_export_about), null, () ->
                    pick(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE)
                            .putExtra(Intent.EXTRA_TITLE, "oriel-settings.json"), EXPORT)));
            keep.addView(ui.line());
            keep.addView(ui.item(ui.icon(R.drawable.ic_menu_update, R.color.ink, 22), getString(R.string.set_import), getString(R.string.set_import_about), null, () ->
                    pick(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE), IMPORT)));
        }
        if (installed) {
            if (keep.getChildCount() > 0) keep.addView(ui.line());
            keep.addView(ui.item(ui.icon(R.drawable.ic_menu_again, R.color.ink, 22), getString(R.string.bar_again), getString(R.string.set_again_about), null,
                    () -> desktopFor(MainActivity.Wish.AGAIN)));
        }
        all.addView(keep);

        all.addView(ui.heading(R.string.set_app));
        LinearLayout app = ui.card();
        if (Language.canChoose()) {
            app.addView(ui.item(ui.icon(R.drawable.ic_menu_language, R.color.ink, 22), getString(R.string.language_app), null, null, () -> Language.choose(this)));
            app.addView(ui.line());
        }
        app.addView(ui.item(ui.icon(R.drawable.ic_menu_help, R.color.ink, 22), getString(R.string.help), null, null, () -> Help.show(this)));
        app.addView(ui.line());
        app.addView(ui.item(ui.icon(R.drawable.ic_menu_about, R.color.ink, 22), getString(R.string.about), About.version(this), null, () -> About.show(this)));
        all.addView(app);
        return scrolling(all);
    }

    private void pick(Intent i, int request) {
        try {
            startActivityForResult(i, request);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.fix_no_page, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        int said;
        try {
            if (request == EXPORT) {
                String text = Core.exportSettings(this);
                try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
                    if (text == null || out == null) throw new IOException("no settings");
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                }
                said = R.string.set_exported;
            } else {
                byte[] all;
                try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                    if (in == null) throw new IOException("no file");
                    byte[] b = new byte[1 << 16];  // a file of ours has some two thousand bytes
                    int n = 0;
                    for (int r; n < b.length && (r = in.read(b, n, b.length - n)) > 0; ) n += r;
                    all = java.util.Arrays.copyOf(b, n);
                }
                int theme = prefs().getInt("theme", 0), taken = Core.importSettings(this, new String(all, StandardCharsets.UTF_8));
                said = taken < 0 ? R.string.set_not_ours : 0;
                if (taken >= 0) {
                    Toast.makeText(this, getResources().getQuantityString(R.plurals.set_imported, taken, taken), Toast.LENGTH_LONG).show();
                    if (prefs().getInt("theme", 0) != theme) Older.theme(this, prefs().getInt("theme", 0));
                }
            }
        } catch (IOException | SecurityException e) {
            said = R.string.set_failed;
        }
        if (said != 0) Toast.makeText(this, said, Toast.LENGTH_LONG).show();
        show(false);
    }
}
