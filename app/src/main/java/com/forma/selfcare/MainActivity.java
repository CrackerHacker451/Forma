package com.forma.selfcare;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.text.InputType;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = 0xff101512;
    private static final int CARD = 0xff1c2520;
    private static final int BORDER = 0xff36443a;
    private static final int INK = 0xfff2f5ee;
    private static final int MUTED = 0xffa5b4a8;
    private static final int ACCENT = 0xffbdeb9e;
    private static final int DARK = 0xff152319;
    private static final int ACCENT_BG = 0xff2e3f32;
    private static final int PICK_PHOTO = 42;

    private SharedPreferences prefs;
    private LinearLayout root, body, nav;
    private ScrollView scroll;
    private String tab = "Study";
    private final java.util.Set<Integer> expandedSubjects = new java.util.HashSet<>();
    private static final int PICK_STUDY_PLAN = 43;
    private String photoSlot = "current";
    private LocalDate lastDate;
    private boolean returningFromNotificationSettings;
    private TextView coachText;

    // Workout Rest Timer state
    private CountDownTimer restTimer;
    private long timerTimeRemainingMs = 60000;
    private long timerTotalDurationMs = 60000;
    private boolean isTimerRunning = false;
    private TextView timerDisplayRef;
    private TextView timerToggleBtnRef;

    private final String[] tabs = {"Study", "Today", "Train", "Care", "Progress", "Profile"};

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("forma_private", MODE_PRIVATE);
        if (!prefs.contains("start")) {
            prefs.edit().putString("start", LocalDate.now().toString()).apply();
        }
        if (state != null) {
            tab = state.getString("tab", "Study");
            photoSlot = state.getString("photoSlot", "current");
            timerTimeRemainingMs = state.getLong("timerTimeRemainingMs", 60000);
            timerTotalDurationMs = state.getLong("timerTotalDurationMs",60000);
            isTimerRunning = state.getBoolean("isTimerRunning", false);
        }
        if ("Life".equals(tab)) tab = "Study";
        Reminders.channel(this);
        Reminders.refresh(this,true);
        if (state == null) openReminderTab(getIntent());
        render();
        if (isTimerRunning && timerTimeRemainingMs > 0) startRestTimer(timerTimeRemainingMs);
    }

    private void openReminderTab(Intent intent) {
        if (intent == null) return;
        String target = intent.getStringExtra("open_tab");
        if ("Today".equals(target) || "Train".equals(target) || "Progress".equals(target)) tab = target;
        intent.removeExtra("open_tab");
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openReminderTab(intent);
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("tab", tab);
        out.putString("photoSlot", photoSlot);
        out.putLong("timerTimeRemainingMs", timerTimeRemainingMs);
        out.putLong("timerTotalDurationMs",timerTotalDurationMs);
        out.putBoolean("isTimerRunning", isTimerRunning);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Reminders.refresh(this, false);
        if (returningFromNotificationSettings || (lastDate != null && !lastDate.equals(LocalDate.now()))) {
            returningFromNotificationSettings = false;
            render();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (restTimer != null) {
            restTimer.cancel();
        }
    }

    private int dp(float x) {
        return Math.round(getResources().getDisplayMetrics().density * x);
    }

    private GradientDrawable bg(int color, int radius, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (strokeColor != 0) {
            d.setStroke(dp(1), strokeColor);
        }
        return d;
    }

    private LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setFontFeatureSettings("kern");
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private void space(LinearLayout p, int n) {
        p.addView(new View(this), new LinearLayout.LayoutParams(1, dp(n)));
    }

    private void add(LinearLayout p, View v) {
        p.addView(v, new LinearLayout.LayoutParams(-1, -2));
    }

    private void weight(LinearLayout p, View v) {
        p.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private void heading(String kicker, String title, String desc) {
        add(body, text(kicker, 12, ACCENT, true));
        space(body, 6);
        add(body, text(title, 32, INK, true));
        space(body, 6);
        add(body, text(desc, 14, MUTED, false));
        space(body, 20);
    }

    private LinearLayout card(LinearLayout p) {
        LinearLayout c = col();
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        c.setBackground(bg(CARD, 20, BORDER));
        add(p, c);
        space(p, 12);
        return c;
    }

    private void title(LinearLayout p, String t) {
        add(p, text(t, 18, INK, true));
        space(p, 8);
    }

    private void desc(LinearLayout p, String t) {
        add(p, text(t, 14, MUTED, false));
    }

    private void label(LinearLayout p, String t) {
        space(p, 8);
        add(p, text(t, 12, ACCENT, true));
        space(p, 8);
    }

    private TextView button(String s, boolean primary, Runnable action) {
        TextView b = text(s, 14, primary ? DARK : INK, true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(14), dp(12), dp(14), dp(12));
        b.setBackground(bg(primary ? ACCENT : BG, 14, primary ? 0 : BORDER));
        b.setOnClickListener(v -> action.run());
        b.setFocusable(true);
        return b;
    }

    private void button(LinearLayout p, String s, boolean primary, Runnable action) {
        add(p, button(s, primary, action));
        space(p, 8);
    }

    private void render() {
        lastDate = LocalDate.now();
        root = col();
        root.setBackgroundColor(BG);
        root.setFitsSystemWindows(false);
        setContentView(root);

        root.setOnApplyWindowInsetsListener((v, i) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets in = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(in.left, in.top, in.right, in.bottom);
            } else {
                v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
            }
            return i;
        });
        root.requestApplyInsets();

        // Top Brand Header
        LinearLayout top = row();
        top.setPadding(dp(20), dp(14), dp(20), dp(14));
        TextView brand = text("FORMA.", 23, ACCENT, true);
        weight(top, brand);
        int streak = Plan.calculateStreak(lastDate, this::count);
        if (streak > 0) {
            TextView streakBadge = text("🔥 " + streak + "d streak", 12, ACCENT, true);
            streakBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
            streakBadge.setBackground(bg(ACCENT_BG, 12, BORDER));
            top.addView(streakBadge);
        } else {
            TextView tag = text("PERSONAL SPACE", 10, MUTED, true);
            top.addView(tag);
        }
        add(root, top);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        body = col();
        body.setPadding(dp(20), dp(8), dp(20), dp(24));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        switch (tab) {
            case "Train":
                train();
                break;
            case "Care":
                care();
                break;
            case "Progress":
                progress();
                break;
            case "Study":
                studies();
                break;
            case "Projects":
                heading("PROJECTS", "Project notes", "Keep components, tasks and deadlines together.");
                studyProject();
                break;
            case "Profile":
                profile();
                break;
            default:
                today();
        }

        // Bottom Navigation Bar
        nav = row();
        nav.setPadding(dp(6), dp(8), dp(6), dp(8));
        nav.setBackgroundColor(CARD);
        for (String t : tabs) {
            TextView b = text(t, 12, t.equals(tab) ? ACCENT : MUTED, t.equals(tab));
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(dp(48));
            b.setBackground(bg(t.equals(tab) ? ACCENT_BG : CARD, 12, t.equals(tab) ? BORDER : 0));
            b.setOnClickListener(v -> {
                tab = t;
                render();
            });
            b.setFocusable(true);
            weight(nav, b);
        }
        add(root, nav);
    }

    private String hk(LocalDate d, int i) {
        return "habit:" + d + ":" + i;
    }

    private int count(LocalDate d) {
        int n = 0;
        for (int i = 0; i < Plan.HABITS.length; i++) {
            if (prefs.getBoolean(hk(d, i), false)) n++;
        }
        return n;
    }

    private int day() {
        try {
            return Plan.journeyDay(LocalDate.parse(prefs.getString("start", LocalDate.now().toString())), LocalDate.now());
        } catch (Exception e) {
            return 1;
        }
    }

    private void bar(LinearLayout p, int value, int max) {
        ProgressBar b = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        b.setMax(max);
        b.setProgress(value);
        b.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        b.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(BORDER));
        p.addView(b, new LinearLayout.LayoutParams(-1, dp(12)));
    }

    private CheckBox check(LinearLayout p, String label, String detail, boolean checked, java.util.function.Consumer<Boolean> change) {
        LinearLayout r = col();
        CheckBox box = new CheckBox(this);
        box.setText(label);
        box.setTextColor(INK);
        box.setTextSize(15);
        box.setMinHeight(dp(48));
        box.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        box.setChecked(checked);
        box.setOnCheckedChangeListener((v, c) -> change.accept(c));
        add(r, box);
        if (detail != null && !detail.isEmpty()) {
            TextView d = text(detail, 12, MUTED, false);
            d.setPadding(dp(36), 0, 0, dp(8));
            add(r, d);
        }
        add(p, r);
        return box;
    }


    private void studies() {
        heading(lastDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)).toUpperCase(Locale.ENGLISH),
                "Study planner", "Tick a topic when you can explain it or solve a problem without notes.");
        int done = 0, total = 0;
        for (int i : StudySyllabus.ORDER) {
            for (String topic : studyTopics(i)) {
                total++;
                if (prefs.getBoolean(studyKey(i) + "_done_" + topic, false)) done++;
            }
        }
        LinearLayout focus = card(body);
        focus.setBackground(bg(ACCENT_BG, 20, BORDER));
        title(focus, "Start here");
        desc(focus, "Physics first · Review a concept, write the formulas, then solve a question.\nMaths next · Do a short written practice set.");
        space(focus, 12);
        desc(focus, done + " of " + total + " topics revised");
        bar(focus, done, Math.max(1, total));
        if (!prefs.getBoolean("study_plan_imported", false)) {
            space(focus, 12);
            button(focus, "Import a prepared study plan", false, this::pickStudyPlan);
        }
        label(body, "SUBJECT CHECKLISTS");
        for (int i : StudySyllabus.ORDER) renderSubject(i);
    }

    private String studyKey(int index) { return "life_subject_" + index; }

    private java.util.Set<String> studyTopics(int i) {
        java.util.Set<String> topics = new java.util.LinkedHashSet<>();
        java.util.Collections.addAll(topics, StudySyllabus.TOPICS[i]);
        for (String topic : prefs.getString(studyKey(i) + "_topics", "").split("\\n")) {
            String trimmed = topic.trim();
            if (!trimmed.isEmpty()) topics.add(trimmed);
        }
        return topics;
    }

    private void renderSubject(int i) {
        String key = studyKey(i);
        LinearLayout subject = card(body);
        title(subject, StudySyllabus.NAMES[i]);
        desc(subject, StudySyllabus.COVERAGE[i]);
        String date = prefs.getString(key + "_date", "");
        String score = prefs.getString(key + "_score", "");
        if (!date.isEmpty()) desc(subject, (prefs.getBoolean(key + "_provisional", false) ? "Provisional exam: " : "Saved exam date: ") + date);
        desc(subject, score.isEmpty() ? "No mark recorded" : "Latest recorded mark: " + score);
        java.util.Set<String> topics = studyTopics(i);
        int done = 0;
        for (String topic : topics) if (prefs.getBoolean(key + "_done_" + topic, false)) done++;
        space(subject, 8);
        desc(subject, done + " / " + topics.size() + " topics revised");
        bar(subject, done, Math.max(1, topics.size()));
        space(subject, 8);
        LinearLayout checklist = col();
        add(subject, checklist);
        boolean expanded = expandedSubjects.contains(i);
        checklist.setVisibility(expanded ? View.VISIBLE : View.GONE);
        TextView toggle = button(expanded ? "Hide syllabus" : "Show syllabus", true, () -> {
            if (!expandedSubjects.add(i)) expandedSubjects.remove(i);
            refreshStudyScroll();
        });
        subject.addView(toggle, subject.indexOfChild(checklist));
        for (String topic : topics) {
            String topicKey = key + "_done_" + topic;
            check(checklist, topic, "", prefs.getBoolean(topicKey, false), value -> {
                prefs.edit().putBoolean(topicKey, value).apply();
                refreshStudyScroll();
            });
        }
        space(subject, 8);
        button(subject, score.isEmpty() ? "Add marks" : "Update marks", false, () -> editStudyMarks(key, i));
    }

    private void refreshStudyScroll() {
        int offset = scroll.getScrollY();
        render();
        scroll.post(() -> scroll.scrollTo(0, offset));
    }

    private void editStudyMarks(String key, int subject) {
        LinearLayout form = col();
        form.setPadding(dp(20), dp(8), dp(20), dp(8));
        String current = prefs.getString(key + "_score", "");
        String[] parts = current.replaceFirst("^IA-2 ", "").split("/", -1);
        EditText marks = field("Marks scored", parts[0], true);
        EditText outOf = field("Out of", parts.length == 2 ? parts[1] : "30", true);
        int decimal = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
        marks.setInputType(decimal);
        outOf.setInputType(decimal);
        label(form, "MARKS SCORED"); add(form, marks);
        label(form, "OUT OF"); add(form, outOf);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(StudySyllabus.NAMES[subject] + " marks")
                .setView(form).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                java.math.BigDecimal got = new java.math.BigDecimal(marks.getText().toString().trim());
                java.math.BigDecimal max = new java.math.BigDecimal(outOf.getText().toString().trim());
                if (got.signum() < 0 || max.signum() <= 0 || got.compareTo(max) > 0) throw new NumberFormatException();
                prefs.edit().putString(key + "_score", got.toPlainString() + "/" + max.toPlainString()).apply();
                dialog.dismiss(); refreshStudyScroll();
            } catch (NumberFormatException e) {
                marks.setError("Enter marks from zero up to the total");
            }
        }));
        dialog.show();
    }

    private void pickStudyPlan() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, PICK_STUDY_PLAN);
    }

    private void importStudyPlan(Uri file) {
        new Thread(() -> {
            try (InputStream in = getContentResolver().openInputStream(file)) {
                if (in == null) throw new IOException("No file");
                java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                for (int n; (n = in.read(chunk)) != -1;) {
                    if (bytes.size() + n > 65536) throw new IOException("Plan too large");
                    bytes.write(chunk, 0, n);
                }
                org.json.JSONObject plan = new org.json.JSONObject(bytes.toString("UTF-8"));
                if (plan.getInt("formaStudyPlan") != 1) throw new IOException("Unknown plan format");
                org.json.JSONArray subjects = plan.getJSONArray("subjects");
                if (subjects.length() < 1 || subjects.length() > StudySyllabus.NAMES.length) throw new IOException("Invalid subject count");
                SharedPreferences.Editor update = prefs.edit();
                java.util.Set<Integer> seen = new java.util.HashSet<>();
                for (int k = 0; k < subjects.length(); k++) {
                    org.json.JSONObject subject = subjects.getJSONObject(k);
                    int id = subject.getInt("id");
                    if (id < 0 || id >= StudySyllabus.NAMES.length || !seen.add(id)) throw new IOException("Invalid subject");
                    String key = studyKey(id);
                    String date = subject.optString("date", "");
                    String score = subject.optString("score", "");
                    if (!date.isEmpty()) {
                        LocalDate.parse(date);
                        if (prefs.getString(key + "_date", "").isEmpty()) {
                            update.putString(key + "_date", date).putBoolean(key + "_provisional", true);
                        }
                    }
                    if (!score.isEmpty()) {
                        if (!score.matches("(IA-2 )?[0-9]{1,4}([.][0-9]{1,3})?/[1-9][0-9]{0,3}")) throw new IOException("Invalid marks");
                        if (prefs.getString(key + "_score", "").isEmpty()) update.putString(key + "_score", score);
                    }
                }
                update.putBoolean("study_plan_imported", true).apply();
                runOnUiThread(() -> {
                    if (!isDestroyed()) { tab = "Study"; render(); Toast.makeText(this, "Study plan imported privately", Toast.LENGTH_SHORT).show(); }
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (!isDestroyed()) Toast.makeText(this, "Could not import this study plan", Toast.LENGTH_LONG).show(); });
            }
        }).start();
    }

    private void studyProject() {
        LinearLayout project=card(body);
        title(project,"Project workspace");
        EditText projectName=field("Project title",prefs.getString("life_project_name",""),false);
        EditText tasks=field("Components, tasks and deadlines",prefs.getString("life_project_tasks",""),false);
        tasks.setSingleLine(false);tasks.setMinLines(4);
        add(project,projectName);space(project,8);add(project,tasks);
        button(project,"Save project notes",true,()->{prefs.edit().putString("life_project_name",projectName.getText().toString()).putString("life_project_tasks",tasks.getText().toString()).apply();Toast.makeText(this,"Saved privately",Toast.LENGTH_SHORT).show();});
    }

    // --- TAB 1: TODAY ---
    private void today() {
        String name = prefs.getString("name", "").trim();
        String greetingName = name.isEmpty() ? "Your daily reset" : "Hello, " + name;
        heading(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)).toUpperCase(Locale.ENGLISH),
                greetingName, "Small actions. Stronger habits. Your pace.");

        LinearLayout coach = card(body);
        title(coach, "Your next step");
        coachText = text(nextStep(lastDate),14,MUTED,false);
        add(coach,coachText);
        space(coach,8);
        button(coach, "Reminders & routine settings", false, () -> { tab = "Profile"; render(); });
        button(coach, "Open study planner", true, () -> { tab = "Study"; render(); });
        button(coach, "Project notes", false, () -> { tab = "Projects"; render(); });
        dailyCheckIn();

        // Daily Mindful Quote Banner
        LinearLayout quoteCard = card(body);
        quoteCard.setBackground(bg(ACCENT_BG, 16, BORDER));
        add(quoteCard, text("DAILY REFLECTION", 10, ACCENT, true));
        space(quoteCard, 4);
        add(quoteCard, text("\"" + Plan.getDailyQuote(lastDate) + "\"", 14, INK, false));

        // 90-Day Journey Progress
        LinearLayout c = card(body);
        label(c, "YOUR 90-DAY JOURNEY");
        add(c, text("Day " + day() + " / 90", 28, INK, true));
        space(c, 8);
        bar(c, day(), 90);
        space(c, 8);
        desc(c, Plan.phase(day()));

        // Habit Streak / Completion Celebration
        int habitsCompleted = count(lastDate);
        if (habitsCompleted == Plan.HABITS.length) {
            LinearLayout celeb = card(body);
            celeb.setBackground(bg(ACCENT_BG, 16, ACCENT));
            add(celeb, text("🎉 Perfect Reset!", 18, ACCENT, true));
            space(celeb, 4);
            add(celeb, text("You've completed all " + Plan.HABITS.length + " habits today! Keep up the momentum.", 13, INK, false));
        }

        // Daily Essentials Checklist
        LinearLayout h = card(body);
        title(h, "Daily essentials");
        TextView summary = text(habitsCompleted + " of " + Plan.HABITS.length + " complete", 14, ACCENT, true);
        add(h, summary);
        space(h, 8);
        final LocalDate date = lastDate;
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(Plan.HABITS.length);
        pb.setProgress(habitsCompleted);
        pb.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(BORDER));
        h.addView(pb, new LinearLayout.LayoutParams(-1, dp(12)));

        for (int i = 0; i < Plan.HABITS.length; i++) {
            final int idx = i;
            check(h, Plan.HABITS[i], Plan.HABIT_DETAILS[i], prefs.getBoolean(hk(date, i), false), v -> {
                prefs.edit().putBoolean(hk(date, idx), v).apply();
                int n = count(date);
                summary.setText(n + " of " + Plan.HABITS.length + " complete");
                pb.setProgress(n);
                if (coachText != null) coachText.setText(nextStep(date));
            });
        }

        // Water Intake Tracker Card
        final int waterGoal = prefs.getInt("water_goal", Plan.DEFAULT_WATER_GOAL);
        LinearLayout wCard = card(body);
        title(wCard, "Daily Hydration");
        int waterIntake = prefs.getInt("water:" + date, 0);
        TextView waterText = text(waterIntake + " / " + waterGoal + " glasses completed", 14, ACCENT, true);
        add(wCard, waterText);
        space(wCard, 8);
        ProgressBar wBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        wBar.setMax(waterGoal);
        wBar.setProgress(waterIntake);
        wBar.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        wBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(BORDER));
        wCard.addView(wBar, new LinearLayout.LayoutParams(-1, dp(12)));
        space(wCard, 10);

        LinearLayout waterBtns = row();
        TextView minusBtn = button("  - Remove  ", false, () -> {
            int current = prefs.getInt("water:" + date, 0);
            if (current > 0) {
                current--;
                prefs.edit().putInt("water:" + date, current).apply();
                waterText.setText(current + " / " + waterGoal + " glasses completed");
                wBar.setProgress(current);
                if (current < waterGoal && prefs.getBoolean(hk(date,2),false)) {
                    prefs.edit().putBoolean(hk(date,2),false).apply();
                    render();
                }
            }
        });
        TextView plusBtn = button("  + Add Glass  ", true, () -> {
            int previous = prefs.getInt("water:" + date, 0);
            if (previous >= 100) return;
            int current = previous + 1;
            prefs.edit().putInt("water:" + date, current).apply();
            if (current >= waterGoal && !prefs.getBoolean(hk(date, 2), false)) {
                prefs.edit().putBoolean(hk(date, 2), true).apply();
                render();
                return;
            }
            waterText.setText(current + " / " + waterGoal + " glasses completed");
            wBar.setProgress(current);
        });
        weight(waterBtns, minusBtn);
        waterBtns.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(waterBtns, plusBtn);
        add(wCard, waterBtns);

        // Today's Movement Card
        LinearLayout w = card(body);
        label(w, "TODAY'S MOVEMENT");
        title(w, Plan.title(date.getDayOfWeek().getValue()));
        desc(w, prefs.getBoolean("gym", false) ? "Gym plan · progress at your own pace" : "Home plan · no equipment required");
        space(w, 12);
        button(w, "Open workout & rest timer", true, () -> {
            tab = "Train";
            render();
        });

        // Note card
        LinearLayout n = card(body);
        title(n, "A note for today");
        desc(n, "Rest, nourish yourself, and choose habits that make you feel well. No appearance scores or perfect streaks required.");
    }

    // --- TAB 2: TRAIN ---
    private void train() {
        boolean gym = prefs.getBoolean("gym", false);
        int dow = lastDate.getDayOfWeek().getValue();
        heading("MOVE / 01", "Build strength", "Balanced workouts for all major muscle groups.");

        // Gym vs Home Selector
        LinearLayout mode = card(body);
        title(mode, "Training setup");
        LinearLayout r = row();
        weight(r, button("Home Plan", !gym, () -> {
            prefs.edit().putBoolean("gym", false).apply();
            render();
        }));
        r.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(r, button("Gym Plan", gym, () -> {
            prefs.edit().putBoolean("gym", true).apply();
            render();
        }));
        add(mode, r);

        // Today's Workout Exercises
        LinearLayout w = card(body);
        title(w, Plan.title(dow));
        desc(w, "Today · log each exercise after completing it.");
        space(w, 8);
        String[] exercises = Plan.exercises(dow, gym);
        String prefix = "workout:" + lastDate + ":" + gym + ":";
        TextView stat = text(workCount(prefix, exercises.length) + " / " + exercises.length + " completed", 14, ACCENT, true);
        add(w, stat);

        for (int i = 0; i < exercises.length; i++) {
            final int index = i;
            String[] parts = exercises[i].split("\\|", 2);
            check(w, parts[0].trim(), parts.length > 1 ? parts[1].trim() : "", prefs.getBoolean(prefix + i, false), v -> {
                prefs.edit().putBoolean(prefix + index, v).apply();
                stat.setText(workCount(prefix, exercises.length) + " / " + exercises.length + " completed");
            });
        }
        space(w, 8);
        button(w, "Mark movement habit complete", true, () -> {
            prefs.edit().putBoolean(hk(lastDate, 3), true).apply();
            Toast.makeText(this, "Movement habit completed!", Toast.LENGTH_SHORT).show();
        });

        // Workout Rest Timer Card
        LinearLayout timerCard = card(body);
        title(timerCard, "Workout Rest Timer");
        desc(timerCard, "Time your rest between exercise sets.");
        space(timerCard, 10);

        LinearLayout timerBox = col();
        timerBox.setGravity(Gravity.CENTER);
        timerBox.setPadding(dp(16), dp(16), dp(16), dp(16));
        timerBox.setBackground(bg(BG, 16, BORDER));

        timerDisplayRef = text(formatTime(timerTimeRemainingMs), 36, ACCENT, true);
        timerDisplayRef.setGravity(Gravity.CENTER);
        timerBox.addView(timerDisplayRef);

        add(timerCard, timerBox);
        space(timerCard, 10);

        // Timer Preset Chips
        LinearLayout presets = row();
        int[] presetSecs = {30, 60, 90, 120};
        for (int pSec : presetSecs) {
            TextView chip = text(pSec + "s", 12, INK, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(12), dp(8), dp(12), dp(8));
            chip.setBackground(bg(CARD, 10, BORDER));
            chip.setOnClickListener(v -> {
                timerTotalDurationMs = pSec * 1000L;
                timerTimeRemainingMs = timerTotalDurationMs;
                if (timerDisplayRef != null) {
                    timerDisplayRef.setText(formatTime(timerTimeRemainingMs));
                }
            });
            weight(presets, chip);
            presets.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
        }
        add(timerCard, presets);
        space(timerCard, 10);

        // Timer Controls
        LinearLayout timerControls = row();
        timerToggleBtnRef = button(isTimerRunning ? "Pause Timer" : "Start Timer", true, () -> {
            if (isTimerRunning) {
                pauseRestTimer();
            } else {
                startRestTimer(timerTimeRemainingMs);
            }
        });
        TextView resetBtn = button("Reset", false, () -> {
            resetRestTimer();
        });
        weight(timerControls, timerToggleBtnRef);
        timerControls.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(timerControls, resetBtn);
        add(timerCard, timerControls);

        // Weekly Schedule Overview
        LinearLayout weekly = card(body);
        title(weekly, "Your 7-day schedule");
        for (int d = 1; d <= 7; d++) {
            LinearLayout rr = row();
            TextView dd = text(DayOfWeek.of(d).toString().substring(0, 3), 13, d == dow ? ACCENT : MUTED, true);
            dd.setWidth(dp(54));
            rr.addView(dd);
            weight(rr, text(Plan.title(d), 14, INK, false));
            rr.setMinimumHeight(dp(35));
            add(weekly, rr);
        }

        // Safety Guide
        LinearLayout guide = card(body);
        title(guide, "Train safely");
        desc(guide, "Warm up for 5 minutes before starting. Rest adequately between sets, maintain proper technique, and stop immediately if you experience sharp pain or dizziness.");
    }

    private String formatTime(long ms) {
        long totalSec = Math.max(0, ms / 1000);
        long mins = totalSec / 60;
        long secs = totalSec % 60;
        return String.format(Locale.ENGLISH, "%02d:%02d", mins, secs);
    }

    private void startRestTimer(long durationMs) {
        if (restTimer != null) restTimer.cancel();
        isTimerRunning = true;
        if (timerToggleBtnRef != null) timerToggleBtnRef.setText("Pause Timer");

        restTimer = new CountDownTimer(durationMs, 200) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerTimeRemainingMs = millisUntilFinished;
                if (timerDisplayRef != null) {
                    timerDisplayRef.setText(formatTime(millisUntilFinished));
                }
            }

            @Override
            public void onFinish() {
                timerTimeRemainingMs = 0;
                isTimerRunning = false;
                if (timerDisplayRef != null) timerDisplayRef.setText("00:00");
                if (timerToggleBtnRef != null) timerToggleBtnRef.setText("Start Timer");
                triggerTimerVibration();
                Toast.makeText(MainActivity.this, "⏱️ Rest time complete! Get ready for your next set.", Toast.LENGTH_LONG).show();
            }
        }.start();
    }

    private void pauseRestTimer() {
        if (restTimer != null) restTimer.cancel();
        isTimerRunning = false;
        if (timerToggleBtnRef != null) timerToggleBtnRef.setText("Start Timer");
    }

    private void resetRestTimer() {
        if (restTimer != null) restTimer.cancel();
        isTimerRunning = false;
        timerTimeRemainingMs = timerTotalDurationMs;
        if (timerDisplayRef != null) timerDisplayRef.setText(formatTime(timerTimeRemainingMs));
        if (timerToggleBtnRef != null) timerToggleBtnRef.setText("Start Timer");
    }

    private void triggerTimerVibration() {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) {
                    Vibrator v = vm.getDefaultVibrator();
                    v.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } else {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        v.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
                    } else {
                        v.vibrate(500);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private int workCount(String prefix, int length) {
        int n = 0;
        for (int i = 0; i < length; i++) {
            if (prefs.getBoolean(prefix + i, false)) n++;
        }
        return n;
    }

    private String nextStep(LocalDate date) {
        if (!prefs.getBoolean(hk(date,0),false)) return "Start with a gentle skincare routine.";
        if (!prefs.getBoolean(hk(date,1),false)) return "Prepare sunscreen if you are heading outdoors.";
        if (!prefs.getBoolean(hk(date,3),false)) return "Plan a little movement or active recovery.";
        if (!prefs.getBoolean(hk(date,4),false)) return "Save a few minutes for your evening routine.";
        return "You've made time for yourself today. Rest and reflect when ready.";
    }

    private void dailyCheckIn() {
        LinearLayout c = card(body);
        title(c, "Daily check-in");
        desc(c, "Optional: how is your energy today? Choose recovery when you need it.");
        String key = "energy:" + lastDate;
        TextView current = text(prefs.getString(key, "Not recorded"), 14, ACCENT, true);
        add(c,current);
        space(c,8);
        LinearLayout options = row();
        for (String value : new String[]{"Low","Okay","High"}) {
            weight(options,button(value,false,() -> {
                prefs.edit().putString(key,value).apply();
                current.setText(value);
            }));
        }
        add(c,options);
        button(c,"Clear check-in",false,() -> { prefs.edit().remove(key).apply(); current.setText("Not recorded"); });
    }

    // --- TAB 3: CARE ---
    private void care() {
        heading("CARE / 02", "Look after yourself", "Simple, practical grooming and personal style.");
        guide("Morning skincare", "Cleanse gently · moisturize · broad-spectrum SPF 30+ · lip balm.", "Reapply sunscreen outdoors according to product directions. Patch-test new items and stop if irritation occurs.");
        guide("Evening skincare", "Cleanse · moisturize · lip balm.", "Avoid harsh scrubs or mixing active chemicals. Consult a specialist for persistent skin concerns.");
        guide("Hair & grooming", "Natural waves · textured fringe · low taper.", "Ask your barber to preserve top length (5–7 cm) with clean edges. Use lightweight styling cream for a clean look.");
        guide("Beard & eyebrows", "Try 1–3 mm even stubble.", "Maintain neck and cheek lines, trim moustache above upper lip, and groom natural eyebrows.");

        // Color Swatches Palette
        LinearLayout c = card(body);
        title(c, "Your style palette");
        desc(c, "Timeless casual combinations.");
        space(c, 12);
        String[] names = {"Black", "Ivory", "Navy", "Olive", "Burgundy", "Chocolate", "Charcoal", "Beige"};
        int[] colors = {0xff222222, 0xffeee5d1, 0xff182940, 0xff606544, 0xff702f3d, 0xff54392e, 0xff414448, 0xffccb697};

        for (int j = 0; j < 2; j++) {
            LinearLayout r = row();
            for (int i = j * 4; i < j * 4 + 4; i++) {
                final int idx = i;
                LinearLayout item = col();
                View sw = new View(this);
                sw.setBackground(bg(colors[i], 8, 0));
                sw.setOnClickListener(v -> Toast.makeText(this, names[idx] + " palette color selected", Toast.LENGTH_SHORT).show());
                item.addView(sw, new LinearLayout.LayoutParams(-1, dp(38)));
                space(item, 5);
                TextView t = text(names[i], 10, MUTED, false);
                t.setGravity(Gravity.CENTER);
                add(item, t);
                item.setPadding(dp(3), 0, dp(3), dp(8));
                weight(r, item);
            }
            add(c, r);
        }
        desc(c, "Pair neutral tees, solid polos, clean trousers, and minimal sneakers. Focus on comfortable fit and clean presentation.");

        guide("Posture & presentation", "Wall slides, mobility work, and upright posture.", "Keep your neck neutral and shoulders relaxed. Posture improves through daily movement and habit.");
        guide("Nourishment & sleep", "Balanced protein, whole foods, hydration, and sleep.", "Include quality protein sources (dal, beans, eggs, curd, paneer, chicken/fish). Aim for 7–9 hours of sleep nightly.");
    }

    private void guide(String title, String first, String more) {
        LinearLayout c = card(body);
        title(c, title);
        add(c, text(first, 15, INK, false));
        space(c, 8);
        desc(c, more);
    }

    // --- TAB 4: PROGRESS ---
    private void progress() {
        heading("REFLECT / 03", "Your progress", "Track habits and milestones, not your worth.");

        // 7-day Habit Graph
        LinearLayout chart = card(body);
        title(chart, "Last 7 days");
        desc(chart, "Daily habits completed out of " + Plan.HABITS.length);
        space(chart, 12);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = lastDate.minusDays(i);
            LinearLayout r = row();
            TextView dateText = text(date.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)), 12, MUTED, false);
            dateText.setWidth(dp(62));
            r.addView(dateText);
            LinearLayout graph = col();
            bar(graph, count(date), Plan.HABITS.length);
            weight(r, graph);
            TextView val = text(" " + count(date) + "/" + Plan.HABITS.length, 12, INK, true);
            r.addView(val);
            r.setMinimumHeight(dp(30));
            add(chart, r);
        }

        // Weight Progress Tracker Card
        LinearLayout wLogCard = card(body);
        title(wLogCard, "Weight Log");
        String currentWeight = prefs.getString("weight:" + lastDate, prefs.getString("kg", ""));
        desc(wLogCard, "Log your weight to monitor trend over time.");
        space(wLogCard, 8);
        EditText wInput = field("Enter weight in kg", currentWeight, true);
        add(wLogCard, wInput);
        space(wLogCard, 8);
        button(wLogCard, "Save Weight Log", true, () -> {
            String val = wInput.getText().toString().trim();
            if (!val.isEmpty()) {
                prefs.edit().putString("weight:" + lastDate, val).putString("kg", val).apply();
                Toast.makeText(this, "Weight logged for today!", Toast.LENGTH_SHORT).show();
            }
        });

        // Photo Journal Card
        LinearLayout ph = card(body);
        title(ph, "Private photo journal");
        desc(ph, "Images are stored in private app storage only. Tap any photo to preview full size.");
        space(ph, 12);
        LinearLayout photos = row();
        weight(photos, photoTile("Starting photo", "start"));
        photos.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(photos, photoTile("Recent photo", "current"));
        add(ph, photos);

        // Daily Reflection Card
        LinearLayout journal = card(body);
        title(journal, "Daily reflection");
        desc(journal, "Log energy levels, strength wins, or thoughts for today.");
        space(journal, 8);
        EditText note = field("Write a reflection note…", prefs.getString("note:" + lastDate, ""), false);
        note.setMinLines(3);
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        add(journal, note);
        space(journal, 8);

        LinearLayout noteBtns = row();
        TextView saveBtn = button("Save Note", true, () -> {
            prefs.edit().putString("note:" + lastDate, note.getText().toString()).apply();
            Toast.makeText(this, "Reflection saved!", Toast.LENGTH_SHORT).show();
        });
        TextView shareBtn = button("Share", false, () -> {
            String textToShare = note.getText().toString().trim();
            if (!textToShare.isEmpty()) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Forma Daily Reflection (" + lastDate + ")");
                shareIntent.putExtra(Intent.EXTRA_TEXT, textToShare);
                startActivity(Intent.createChooser(shareIntent, "Share Reflection"));
            } else {
                Toast.makeText(this, "Write a note to share", Toast.LENGTH_SHORT).show();
            }
        });
        weight(noteBtns, saveBtn);
        noteBtns.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(noteBtns, shareBtn);
        add(journal, noteBtns);

        // Saved Reflections History
        LinearLayout history = card(body);
        title(history, "Recent reflections");
        boolean any = false;
        for (int i = 0; i < 7; i++) {
            LocalDate d = lastDate.minusDays(i);
            String s = prefs.getString("note:" + d, "").trim();
            if (!s.isEmpty()) {
                any = true;
                label(history, d.toString());
                desc(history, s);
            }
        }
        if (!any) desc(history, "Your saved reflections will appear here.");
    }

    private File photo(String slot) {
        return new File(getFilesDir(), "journal_" + slot + ".jpg");
    }

    private LinearLayout photoTile(String labelStr, String slot) {
        LinearLayout c = col();
        add(c, text(labelStr, 13, INK, true));
        space(c, 8);
        ImageView im = new ImageView(this);
        im.setBackground(bg(BG, 12, BORDER));
        im.setScaleType(ImageView.ScaleType.FIT_CENTER);
        im.setContentDescription(labelStr);

        File f = photo(slot);
        if (f.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (bmp != null) {
                im.setImageBitmap(bmp);
                im.setOnClickListener(v -> showPhotoPreviewDialog(bmp, labelStr));
            }
        }

        c.addView(im, new LinearLayout.LayoutParams(-1, dp(160)));
        space(c, 8);

        button(c, f.exists() ? "Replace Photo" : "Add Photo", false, () -> {
            photoSlot = slot;
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_PHOTO);
        });

        if (f.exists()) {
            button(c, "Remove", false, () -> new AlertDialog.Builder(this)
                    .setTitle("Remove photo?")
                    .setMessage("Delete this stored journal photo?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Remove", (d, w) -> {
                        if (!photo(slot).delete()) {
                            Toast.makeText(this, "Could not remove photo", Toast.LENGTH_SHORT).show();
                        }
                        render();
                    }).show());
        }
        return c;
    }

    private void showPhotoPreviewDialog(Bitmap bitmap, String titleStr) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout content = col();
        content.setBackgroundColor(BG);
        content.setPadding(dp(16), dp(32), dp(16), dp(32));

        TextView titleView = text(titleStr, 20, ACCENT, true);
        titleView.setGravity(Gravity.CENTER);
        content.addView(titleView);
        space(content, 16);

        ImageView fullImg = new ImageView(this);
        fullImg.setImageBitmap(bitmap);
        fullImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        content.addView(fullImg, new LinearLayout.LayoutParams(-1, 0, 1f));
        space(content, 16);

        TextView closeBtn = button("Close Preview", true, dialog::dismiss);
        content.addView(closeBtn);

        dialog.setContentView(content);
        dialog.show();
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        if (req == PICK_STUDY_PLAN) { importStudyPlan(data.getData()); return; }
        if (req != PICK_PHOTO) return;

        Uri uri = data.getData();
        final String slot = photoSlot;
        Toast.makeText(this, "Importing photo...", Toast.LENGTH_SHORT).show();

        new Thread(() -> {
            File temp = new File(getFilesDir(), "photo_" + slot + ".tmp");
            try {
                Bitmap bitmap;
                if (Build.VERSION.SDK_INT >= 28) {
                    bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), uri), (decoder, info, source) -> {
                        Size size = info.getSize();
                        double scale = Math.min(1, 1200.0 / Math.max(size.getWidth(), size.getHeight()));
                        decoder.setTargetSize(Math.max(1, (int) (size.getWidth() * scale)), Math.max(1, (int) (size.getHeight() * scale)));
                        decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    });
                } else {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    try (InputStream in = getContentResolver().openInputStream(uri)) {
                        BitmapFactory.decodeStream(in, null, o);
                    }
                    o.inSampleSize = 1;
                    while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1200) o.inSampleSize *= 2;
                    o.inJustDecodeBounds = false;
                    try (InputStream in = getContentResolver().openInputStream(uri)) {
                        bitmap = BitmapFactory.decodeStream(in, null, o);
                    }
                }
                if (bitmap == null) throw new IOException("Invalid image file");
                try (FileOutputStream out = new FileOutputStream(temp)) {
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) throw new IOException("Compress failed");
                }
                bitmap.recycle();
                Files.move(temp.toPath(), photo(slot).toPath(), StandardCopyOption.REPLACE_EXISTING);
                runOnUiThread(() -> {
                    if (!isDestroyed()) render();
                });
            } catch (Exception e) {
                temp.delete();
                runOnUiThread(() -> Toast.makeText(this, "Unable to import photo", Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private EditText field(String hint, String value, boolean number) {
        EditText e = new EditText(this);
        e.setTextColor(INK);
        e.setHintTextColor(MUTED);
        e.setTextSize(15);
        e.setHint(hint);
        e.setText(value);
        e.setPadding(dp(12), dp(12), dp(12), dp(12));
        e.setBackground(bg(BG, 12, BORDER));
        e.setInputType(number ? (InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL) : InputType.TYPE_CLASS_TEXT);
        e.setMinHeight(dp(48));
        return e;
    }

    // --- TAB 5: PROFILE ---
    private void profile() {
        heading("SETTINGS / 04", "Your space", "Adjust preferences to fit your routine.");

        LinearLayout p = card(body);
        title(p, "Personal preferences");

        label(p, "DISPLAY NAME (OPTIONAL)");
        EditText name = field("Your name", prefs.getString("name", ""), false);
        add(p, name);

        label(p, "BODY WEIGHT IN KG (OPTIONAL)");
        EditText kg = field("e.g. 68", prefs.getString("kg", ""), true);
        add(p, kg);

        label(p, "NUTRITION GUIDANCE");
        CheckBox adult = new CheckBox(this);
        adult.setText("I am an adult and want protein target estimates");
        adult.setTextColor(INK);
        adult.setChecked(prefs.getBoolean("adult", false));
        adult.setMinHeight(dp(48));
        add(p, adult);

        space(p, 8);
        TextView protein = text(proteinText(prefs.getString("kg", ""), adult.isChecked()), 14, ACCENT, true);
        add(p, protein);

        space(p, 12);
        button(p, "Save preferences", true, () -> {
            String value = kg.getText().toString().trim();
            if (!value.isEmpty()) {
                try {
                    double n = Double.parseDouble(value);
                    if (!Double.isFinite(n) || n <= 0 || n > 500) throw new Exception();
                } catch (Exception e) {
                    kg.setError("Enter a valid weight (1-500 kg)");
                    return;
                }
            }
            prefs.edit()
                    .putString("name", name.getText().toString().trim())
                    .putString("kg", value)
                    .putBoolean("adult", adult.isChecked())
                    .apply();
            protein.setText(proteinText(value, adult.isChecked()));
            Toast.makeText(this, "Preferences saved!", Toast.LENGTH_SHORT).show();
        });
        desc(p, "General guidance estimate for active adults engaging in strength training. Consult a healthcare provider for personalized medical advice.");

        reminderSettings();

        LinearLayout routine = card(body);
        title(routine,"Routine preferences");
        desc(routine,"Set a personal hydration tracking goal; needs vary. This is not a medical recommendation.");
        EditText goal = field("Glasses",Integer.toString(prefs.getInt("water_goal",Plan.DEFAULT_WATER_GOAL)),true);
        add(routine,goal);
        button(routine,"Save hydration goal",false,() -> {
            try {
                int n = Integer.parseInt(goal.getText().toString().trim());
                if(n<1 || n>20) throw new NumberFormatException();
                prefs.edit().putInt("water_goal",n).apply();
                Toast.makeText(this,"Goal saved",Toast.LENGTH_SHORT).show();
            } catch(NumberFormatException e) { goal.setError("Enter a whole number from 1 to 20"); }
        });

        // Privacy Section
        LinearLayout privacy = card(body);
        title(privacy, "Privacy & Offline Security");
        desc(privacy, "Forma is 100% offline. Zero network permission, zero cloud uploads, zero tracking. Journal entries and photos are stored in Android app-private storage. No separate app-level encryption is implemented.");
        space(privacy, 12);
        button(privacy, "Clear All App Data", false, () -> new AlertDialog.Builder(this)
                .setTitle("Delete all local data?")
                .setMessage("This permanently clears habits, notes, study and budget records, weight history, and journal photos.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    boolean ok = true;
                    for (String s : new String[]{"start", "current"}) {
                        File f = photo(s);
                        if (f.exists() && !f.delete()) ok = false;
                    }
                    Reminders.cancelAll(this);
                    prefs.edit().clear().putString("start", LocalDate.now().toString()).commit();
                    Toast.makeText(this, ok ? "Local data cleared" : "Some photo files could not be deleted", Toast.LENGTH_LONG).show();
                    tab = "Study";
                    render();
                }).show());

        // About Card
        LinearLayout about = card(body);
        title(about, "About Forma");
        desc(about, "An offline study, self-care and strength companion.");
    }

    private void reminderSettings() {
        LinearLayout c = card(body);
        title(c,"Smart reminders");
        desc(c,Reminders.allowed(this) ? "Notifications are available. Choose your routine below." : "Notifications are blocked. Enable them to receive reminders.");
        space(c,8);
        button(c,"Enable notifications",true,() -> {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED && !prefs.getBoolean("notification_requested",false)) {
                prefs.edit().putBoolean("notification_requested",true).apply();
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},71);
            } else {
                returningFromNotificationSettings = true;
                startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));
            }
        });
        button(c,"Use suggested reminder schedule",false,() -> {
            for (int i=0;i<Reminders.NAMES.length;i++) {
                prefs.edit().putBoolean("reminder_on_"+i,true).apply();
                Reminders.schedule(this,i);
            }
            render();
        });
        for (int i=0;i<Reminders.NAMES.length;i++) {
            final int id=i;
            check(c,Reminders.NAMES[i],i==3?"Every Sunday":"Every day",Reminders.enabled(this,id),v -> {
                prefs.edit().putBoolean("reminder_on_"+id,v).apply();
                Reminders.schedule(this,id);
            });
            int m=Reminders.minute(this,id);
            button(c,String.format(Locale.getDefault(),"Change time · %02d:%02d",m/60,m%60),false,() ->
                new android.app.TimePickerDialog(this,(picker,hour,min)->{
                    prefs.edit().putInt("reminder_min_"+id,hour*60+min).apply();
                    Reminders.schedule(this,id);
                    render();
                },m/60,m%60,true).show());
        }
        button(c,"Send test notification",false,() -> Toast.makeText(this,Reminders.test(this) ? "Test notification sent" : "Allow notifications in Android settings first",Toast.LENGTH_LONG).show());
        desc(c,"Reminders skip completed routines. Android may delay delivery during battery saving. Force-stopped apps must be reopened.");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if (requestCode==71) { Reminders.refresh(this,true); render(); }
    }

    private String proteinText(String value, boolean adult) {
        if (!adult) return "Optional protein estimate disabled.";
        try {
            double n = Double.parseDouble(value);
            if (n > 0 && n <= 500) return "Estimated protein target: " + Plan.protein(n);
        } catch (Exception ignored) {}
        return "Enter weight and save to compute target.";
    }
}
