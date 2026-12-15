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
import java.util.List;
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
    private static final int PICK_STUDY_PLAN = 43;

    private SharedPreferences prefs;
    private LinearLayout root, body, nav;
    private ScrollView scroll;
    private String tab = "Schedule";
    private final java.util.Set<Integer> expandedSubjects = new java.util.HashSet<>();
    private String photoSlot = "current";
    private LocalDate lastDate;
    private boolean returningFromNotificationSettings;

    // Workout Rest Timer state
    private CountDownTimer restTimer;
    private long timerTimeRemainingMs = 60000;
    private long timerTotalDurationMs = 60000;
    private boolean isTimerRunning = false;
    private TextView timerDisplayRef;
    private TextView timerToggleBtnRef;

    // Focus Session state
    private CountDownTimer focusTimer;
    private boolean isFocusTimerRunning = false;

    private final String[] tabs = {"Schedule", "Analytics", "Today", "Train", "Study", "Care", "Progress", "Profile"};

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("forma_private", MODE_PRIVATE);
        if (!prefs.contains("start")) {
            prefs.edit().putString("start", LocalDate.now().toString()).apply();
        }
        if (state != null) {
            tab = state.getString("tab", "Schedule");
            photoSlot = state.getString("photoSlot", "current");
            timerTimeRemainingMs = state.getLong("timerTimeRemainingMs", 60000);
            timerTotalDurationMs = state.getLong("timerTotalDurationMs", 60000);
            isTimerRunning = state.getBoolean("isTimerRunning", false);
        }
        if ("Life".equals(tab)) tab = "Schedule";
        Reminders.channel(this);
        Reminders.refresh(this, true);
        ScheduleAlarmManager.ensureChannel(this);

        if (state == null) openReminderTab(getIntent());
        render();
        if (isTimerRunning && timerTimeRemainingMs > 0) startRestTimer(timerTimeRemainingMs);
    }

    private void openReminderTab(Intent intent) {
        if (intent == null) return;
        String target = intent.getStringExtra("open_tab");
        if (target != null && !target.isEmpty()) {
            for (String t : tabs) {
                if (t.equalsIgnoreCase(target)) {
                    tab = t;
                    break;
                }
            }
        }
        intent.removeExtra("open_tab");
    }

    @Override
    protected void onNewIntent(Intent intent) {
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
        out.putLong("timerTotalDurationMs", timerTotalDurationMs);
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
        if (restTimer != null) restTimer.cancel();
        if (focusTimer != null) focusTimer.cancel();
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

        // Top Brand & Metrics Header
        LinearLayout top = row();
        top.setPadding(dp(20), dp(14), dp(20), dp(14));
        TextView brand = text("FORMA.", 23, ACCENT, true);
        weight(top, brand);

        int streak = Plan.calculateStreak(lastDate, this::count);
        int adherence = ActivityTracker.calculateAdherenceScore(this, lastDate);

        LinearLayout badges = row();
        if (streak > 0) {
            TextView streakBadge = text("🔥 " + streak + "d", 12, ACCENT, true);
            streakBadge.setPadding(dp(8), dp(4), dp(8), dp(4));
            streakBadge.setBackground(bg(ACCENT_BG, 12, BORDER));
            badges.addView(streakBadge);
            badges.addView(new View(this), new LinearLayout.LayoutParams(dp(6), 1));
        }

        TextView adhBadge = text("⚡ " + adherence + "%", 12, INK, true);
        adhBadge.setPadding(dp(8), dp(4), dp(8), dp(4));
        adhBadge.setBackground(bg(CARD, 12, BORDER));
        badges.addView(adhBadge);

        top.addView(badges);
        add(root, top);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        body = col();
        body.setPadding(dp(20), dp(8), dp(20), dp(24));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        switch (tab) {
            case "Schedule":
                schedule();
                break;
            case "Analytics":
                analytics();
                break;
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
        nav.setPadding(dp(4), dp(6), dp(4), dp(6));
        nav.setBackgroundColor(CARD);
        for (String t : tabs) {
            TextView b = text(t, 11, t.equals(tab) ? ACCENT : MUTED, t.equals(tab));
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(dp(44));
            b.setBackground(bg(t.equals(tab) ? ACCENT_BG : CARD, 10, t.equals(tab) ? BORDER : 0));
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

    // --- TAB 1: SCHEDULE (AUTOMATIC GENERATION & ALARM TRACKING) ---
    private void schedule() {
        heading("SCHEDULE / 01", "Smart Daily Agenda", "Auto-generated time blocks with interactive alarms and focus timers.");

        // Re-Generate Action Card
        LinearLayout actionCard = card(body);
        title(actionCard, "Automated Schedule Generator");
        desc(actionCard, "Calculates optimal study, fitness, and recovery blocks based on your profile.");
        space(actionCard, 8);
        button(actionCard, "⚡ Re-Generate Smart Schedule", true, () -> {
            ScheduleEngine.generateAutoSchedule(this, lastDate);
            Toast.makeText(this, "Smart daily schedule generated!", Toast.LENGTH_SHORT).show();
            render();
        });

        // Time Blocks Timeline
        List<ScheduleEngine.TimeBlock> blocks = ScheduleEngine.getSchedule(this, lastDate);
        LinearLayout timelineCard = card(body);
        title(timelineCard, "Today's Time Blocks (" + lastDate + ")");
        int adh = ActivityTracker.calculateAdherenceScore(this, lastDate);
        TextView adhText = text("Adherence Score: " + adh + "%", 14, ACCENT, true);
        add(timelineCard, adhText);
        space(timelineCard, 12);

        for (int i = 0; i < blocks.size(); i++) {
            final int idx = i;
            ScheduleEngine.TimeBlock block = blocks.get(i);

            LinearLayout blockBox = col();
            blockBox.setPadding(dp(12), dp(12), dp(12), dp(12));
            blockBox.setBackground(bg(block.isCompleted ? ACCENT_BG : BG, 14, BORDER));

            LinearLayout headerRow = row();
            TextView timeTag = text(block.startTime + " - " + block.endTime, 13, ACCENT, true);
            timeTag.setPadding(dp(8), dp(3), dp(8), dp(3));
            timeTag.setBackground(bg(CARD, 8, BORDER));
            headerRow.addView(timeTag);

            headerRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
            TextView catTag = text(block.category.toUpperCase(Locale.ENGLISH), 10, MUTED, true);
            weight(headerRow, catTag);

            CheckBox doneBox = new CheckBox(this);
            doneBox.setChecked(block.isCompleted);
            doneBox.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));
            doneBox.setOnCheckedChangeListener((v, isChecked) -> {
                block.isCompleted = isChecked;
                ScheduleEngine.saveSchedule(this, lastDate, blocks);
                if (isChecked) {
                    ActivityTracker.logActivity(this, lastDate, block.category, block.title, block.durationMinutes);
                    Toast.makeText(this, "Logged activity: " + block.title, Toast.LENGTH_SHORT).show();
                }
                adhText.setText("Adherence Score: " + ActivityTracker.calculateAdherenceScore(this, lastDate) + "%");
            });
            headerRow.addView(doneBox);
            add(blockBox, headerRow);

            space(blockBox, 6);
            TextView bTitle = text(block.title, 15, INK, true);
            add(blockBox, bTitle);
            space(blockBox, 10);

            // Controls: Alarm & Focus Session
            LinearLayout ctrlRow = row();
            TextView alarmBtn = text(block.hasAlarm ? "🔔 Alarm Active" : "⏰ Set Alarm", 12, block.hasAlarm ? ACCENT : MUTED, true);
            alarmBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
            alarmBtn.setBackground(bg(CARD, 10, BORDER));
            alarmBtn.setOnClickListener(v -> {
                block.hasAlarm = !block.hasAlarm;
                ScheduleEngine.saveSchedule(this, lastDate, blocks);
                if (block.hasAlarm) {
                    ScheduleAlarmManager.setBlockAlarm(this, block.id, block.title, block.startTime);
                    Toast.makeText(this, "Alarm set for " + block.startTime + " (" + block.title + ")", Toast.LENGTH_SHORT).show();
                } else {
                    ScheduleAlarmManager.cancelBlockAlarm(this, block.id);
                    Toast.makeText(this, "Alarm cancelled", Toast.LENGTH_SHORT).show();
                }
                render();
            });

            TextView focusBtn = text("▶️ Focus Session", 12, DARK, true);
            focusBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
            focusBtn.setBackground(bg(ACCENT, 10, 0));
            focusBtn.setOnClickListener(v -> showFocusTimerDialog(block));

            weight(ctrlRow, alarmBtn);
            ctrlRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
            weight(ctrlRow, focusBtn);
            add(blockBox, ctrlRow);

            add(timelineCard, blockBox);
            space(timelineCard, 10);
        }

        // Custom Time Block Creator Card
        LinearLayout createCard = card(body);
        title(createCard, "Add Custom Time Block");
        EditText inputTitle = field("Title (e.g. Project Review)", "", false);
        add(createCard, inputTitle);
        space(createCard, 6);
        EditText inputStart = field("Start Time (e.g. 15:45)", "", false);
        add(createCard, inputStart);
        space(createCard, 6);
        EditText inputEnd = field("End Time (e.g. 16:30)", "", false);
        add(createCard, inputEnd);
        space(createCard, 8);
        button(createCard, "Add Block to Schedule", true, () -> {
            String t = inputTitle.getText().toString().trim();
            String sTime = inputStart.getText().toString().trim();
            String eTime = inputEnd.getText().toString().trim();
            if (t.isEmpty() || sTime.isEmpty() || eTime.isEmpty()) {
                Toast.makeText(this, "Please enter Title, Start and End time", Toast.LENGTH_SHORT).show();
                return;
            }
            String id = "custom_" + System.currentTimeMillis();
            blocks.add(new ScheduleEngine.TimeBlock(id, t, "Custom", sTime, eTime, 45, false, false));
            ScheduleEngine.saveSchedule(this, lastDate, blocks);
            Toast.makeText(this, "Custom block added!", Toast.LENGTH_SHORT).show();
            render();
        });
    }

    private void showFocusTimerDialog(ScheduleEngine.TimeBlock block) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout content = col();
        content.setBackgroundColor(BG);
        content.setPadding(dp(20), dp(32), dp(20), dp(32));
        content.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView tag = text("FOCUS SESSION", 12, ACCENT, true);
        content.addView(tag);
        space(content, 8);

        TextView bTitle = text(block.title, 22, INK, true);
        bTitle.setGravity(Gravity.CENTER);
        content.addView(bTitle);
        space(content, 24);

        final long durationMs = block.durationMinutes * 60 * 1000L;
        final long[] remainingMs = {durationMs};

        TextView timerDisplay = text(formatTime(durationMs), 48, ACCENT, true);
        timerDisplay.setGravity(Gravity.CENTER);
        content.addView(timerDisplay);
        space(content, 32);

        LinearLayout controls = row();
        TextView toggleBtn = button("Start Session", true, () -> {});
        toggleBtn.setOnClickListener(v -> {
            if (isFocusTimerRunning) {
                if (focusTimer != null) focusTimer.cancel();
                isFocusTimerRunning = false;
                toggleBtn.setText("Resume Session");
            } else {
                isFocusTimerRunning = true;
                toggleBtn.setText("Pause Session");
                focusTimer = new CountDownTimer(remainingMs[0], 500) {
                    @Override
                    public void onTick(long millisUntilFinished) {
                        remainingMs[0] = millisUntilFinished;
                        timerDisplay.setText(formatTime(millisUntilFinished));
                    }

                    @Override
                    public void onFinish() {
                        isFocusTimerRunning = false;
                        timerDisplay.setText("00:00");
                        triggerTimerVibration();
                        ActivityTracker.logActivity(MainActivity.this, lastDate, block.category, block.title, block.durationMinutes);
                        Toast.makeText(MainActivity.this, "🎉 Focus Session Complete! Activity logged.", Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                        render();
                    }
                }.start();
            }
        });

        TextView stopBtn = button("Close", false, () -> {
            if (focusTimer != null) focusTimer.cancel();
            isFocusTimerRunning = false;
            dialog.dismiss();
        });

        weight(controls, toggleBtn);
        controls.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(controls, stopBtn);
        content.addView(controls, new LinearLayout.LayoutParams(-1, -2));

        dialog.setContentView(content);
        dialog.show();
    }

    // --- TAB 2: ANALYTICS (ACTIVITY TRACKING & SCHEDULE ANALYSIS) ---
    private void analytics() {
        heading("ANALYTICS / 02", "User Activity Analysis", "Insights and execution score derived from your daily tracking.");

        // Schedule Adherence Gauge Card
        LinearLayout adhCard = card(body);
        title(adhCard, "Schedule Adherence Score");
        int adherence = ActivityTracker.calculateAdherenceScore(this, lastDate);

        LinearLayout scoreBox = col();
        scoreBox.setGravity(Gravity.CENTER);
        scoreBox.setPadding(dp(16), dp(16), dp(16), dp(16));
        scoreBox.setBackground(bg(BG, 16, BORDER));

        TextView scoreNum = text(adherence + "%", 42, ACCENT, true);
        scoreBox.addView(scoreNum);
        space(scoreBox, 4);

        String tierStr = adherence >= 80 ? "⚡ High Execution Tier" : adherence >= 50 ? "📈 Solid Daily Momentum" : "🌱 Routine Building Phase";
        TextView scoreTier = text(tierStr, 13, MUTED, true);
        scoreBox.addView(scoreTier);
        add(adhCard, scoreBox);
        space(adhCard, 12);

        bar(adhCard, adherence, 100);

        // Activity Breakdown Card
        LinearLayout breakCard = card(body);
        title(breakCard, "Daily Activity Breakdown");
        int studyMins = ActivityTracker.getTotalCategoryMinutes(this, lastDate, "Study");
        int workoutMins = ActivityTracker.getTotalCategoryMinutes(this, lastDate, "Train");
        int waterIntake = prefs.getInt("water:" + lastDate, 0);

        add(breakCard, text("• Study Focus Time: " + studyMins + " mins (" + String.format(Locale.ENGLISH, "%.1f", studyMins / 60.0) + " hrs)", 14, INK, false));
        space(breakCard, 6);
        add(breakCard, text("• Movement / Fitness: " + workoutMins + " mins", 14, INK, false));
        space(breakCard, 6);
        add(breakCard, text("• Hydration Intake: " + waterIntake + " / " + Plan.DEFAULT_WATER_GOAL + " glasses", 14, INK, false));
        space(breakCard, 6);
        add(breakCard, text("• Essentials Completed: " + count(lastDate) + " / " + Plan.HABITS.length, 14, INK, false));

        // Smart Insights Card
        LinearLayout insightCard = card(body);
        title(insightCard, "Schedule Analytics Insights");
        String summary = ActivityTracker.generateAnalyticsSummary(this, lastDate);
        desc(insightCard, summary);

        // 7-Day Adherence Trends
        LinearLayout historyCard = card(body);
        title(historyCard, "7-Day Adherence History");
        desc(historyCard, "Adherence percentage over the past week.");
        space(historyCard, 12);

        for (int i = 6; i >= 0; i--) {
            LocalDate date = lastDate.minusDays(i);
            int dayAdh = ActivityTracker.calculateAdherenceScore(this, date);

            LinearLayout r = row();
            TextView dateText = text(date.format(DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)), 12, MUTED, false);
            dateText.setWidth(dp(62));
            r.addView(dateText);

            LinearLayout graph = col();
            bar(graph, dayAdh, 100);
            weight(r, graph);

            TextView val = text(" " + dayAdh + "%", 12, INK, true);
            r.addView(val);
            r.setMinimumHeight(dp(30));
            add(historyCard, r);
        }
    }

    // --- TAB 3: TODAY ---
    private void today() {
        String name = prefs.getString("name", "").trim();
        String greetingName = name.isEmpty() ? "Your daily reset" : "Hello, " + name;
        heading(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)).toUpperCase(Locale.ENGLISH),
                greetingName, "Small actions. Stronger habits. Your pace.");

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
            });
        }

        // Water Intake Tracker Card
        LinearLayout wCard = card(body);
        title(wCard, "Daily Hydration");
        int waterIntake = prefs.getInt("water:" + date, 0);
        TextView waterText = text(waterIntake + " / " + Plan.DEFAULT_WATER_GOAL + " glasses completed", 14, ACCENT, true);
        add(wCard, waterText);
        space(wCard, 8);
        ProgressBar wBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        wBar.setMax(Plan.DEFAULT_WATER_GOAL);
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
                waterText.setText(current + " / " + Plan.DEFAULT_WATER_GOAL + " glasses completed");
                wBar.setProgress(current);
            }
        });
        TextView plusBtn = button("  + Add Glass  ", true, () -> {
            int current = prefs.getInt("water:" + date, 0) + 1;
            prefs.edit().putInt("water:" + date, current).apply();
            if (current >= Plan.DEFAULT_WATER_GOAL) {
                prefs.edit().putBoolean(hk(date, 2), true).apply();
            }
            waterText.setText(current + " / " + Plan.DEFAULT_WATER_GOAL + " glasses completed");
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
    }

    // --- TAB 4: TRAIN ---
    private void train() {
        boolean gym = prefs.getBoolean("gym", false);
        int dow = lastDate.getDayOfWeek().getValue();
        heading("MOVE / 03", "Build strength", "Balanced workouts for all major muscle groups.");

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
            ActivityTracker.logActivity(this, lastDate, "Train", Plan.title(dow), 45);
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

        LinearLayout timerControls = row();
        timerToggleBtnRef = button(isTimerRunning ? "Pause Timer" : "Start Timer", true, () -> {
            if (isTimerRunning) {
                pauseRestTimer();
            } else {
                startRestTimer(timerTimeRemainingMs);
            }
        });
        TextView resetBtn = button("Reset", false, () -> resetRestTimer());
        weight(timerControls, timerToggleBtnRef);
        timerControls.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(timerControls, resetBtn);
        add(timerCard, timerControls);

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
                Toast.makeText(MainActivity.this, "⏱️ Rest time complete!", Toast.LENGTH_LONG).show();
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

    // --- TAB 5: STUDY ---
    private void studies() {
        heading("ACADEMICS", "Study Syllabus", "Course syllabus and topic progress.");

        for (int i : StudySyllabus.ORDER) {
            renderSubject(i);
        }

        LinearLayout projCard = card(body);
        title(projCard, "Project Notes");
        desc(projCard, "Manage tasks, components, and deadlines.");
        space(projCard, 8);
        button(projCard, "Open Projects", true, () -> {
            tab = "Projects";
            render();
        });
    }

    private void renderSubject(int i) {
        LinearLayout c = card(body);
        title(c, StudySyllabus.NAMES[i]);
        desc(c, StudySyllabus.COVERAGE[i]);
        space(c, 8);

        String[] topics = StudySyllabus.TOPICS[i];
        int done = 0;
        for (int k = 0; k < topics.length; k++) {
            if (prefs.getBoolean("study_topic:" + i + ":" + k, false)) done++;
        }

        TextView stat = text(done + " of " + topics.length + " topics completed", 13, ACCENT, true);
        add(c, stat);
        space(c, 8);

        bar(c, done, topics.length);
        space(c, 8);

        boolean expanded = expandedSubjects.contains(i);
        button(c, expanded ? "Hide topics" : "View topics (" + topics.length + ")", false, () -> {
            if (expanded) expandedSubjects.remove(i);
            else expandedSubjects.add(i);
            render();
        });

        if (expanded) {
            space(c, 8);
            for (int k = 0; k < topics.length; k++) {
                final int topicIdx = k;
                check(c, topics[k], "", prefs.getBoolean("study_topic:" + i + ":" + k, false), v -> {
                    prefs.edit().putBoolean("study_topic:" + i + ":" + topicIdx, v).apply();
                    if (v) ActivityTracker.logActivity(this, lastDate, "Study", topics[topicIdx], 30);
                    render();
                });
            }
        }
    }

    private void studyProject() {
        LinearLayout c = card(body);
        title(c, "Active Projects");
        desc(c, "Track software and system components.");
        space(c, 8);

        EditText titleInput = field("Project Name", "", false);
        add(c, titleInput);
        space(c, 6);
        EditText descInput = field("Notes / Tasks", "", false);
        add(c, descInput);
        space(c, 8);

        button(c, "Save Project Note", true, () -> {
            String name = titleInput.getText().toString().trim();
            String notes = descInput.getText().toString().trim();
            if (!name.isEmpty()) {
                prefs.edit().putString("project:" + name, notes).apply();
                Toast.makeText(this, "Project saved!", Toast.LENGTH_SHORT).show();
                render();
            }
        });
    }

    // --- TAB 6: CARE ---
    private void care() {
        heading("CARE / 06", "Look after yourself", "Simple, practical grooming and personal style.");
        guide("Morning skincare", "Cleanse gently · moisturize · broad-spectrum SPF 30+ · lip balm.", "Reapply sunscreen outdoors according to product directions.");
        guide("Evening skincare", "Cleanse · moisturize · lip balm.", "Avoid harsh scrubs or mixing active chemicals.");
        guide("Hair & grooming", "Natural waves · textured fringe · low taper.", "Ask your barber to preserve top length (5–7 cm) with clean edges.");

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
    }

    private void guide(String title, String first, String more) {
        LinearLayout c = card(body);
        title(c, title);
        add(c, text(first, 15, INK, false));
        space(c, 8);
        desc(c, more);
    }

    // --- TAB 7: PROGRESS ---
    private void progress() {
        heading("REFLECT / 07", "Your progress", "Track habits and milestones, not your worth.");

        LinearLayout chart = card(body);
        title(chart, "Last 7 days habits");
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
                Toast.makeText(this, "Weight logged!", Toast.LENGTH_SHORT).show();
            }
        });

        LinearLayout ph = card(body);
        title(ph, "Private photo journal");
        desc(ph, "Images are stored in private app storage. Tap photo to preview.");
        space(ph, 12);
        LinearLayout photos = row();
        weight(photos, photoTile("Starting photo", "start"));
        photos.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(photos, photoTile("Recent photo", "current"));
        add(ph, photos);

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
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Forma Reflection (" + lastDate + ")");
                shareIntent.putExtra(Intent.EXTRA_TEXT, textToShare);
                startActivity(Intent.createChooser(shareIntent, "Share Reflection"));
            }
        });
        weight(noteBtns, saveBtn);
        noteBtns.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        weight(noteBtns, shareBtn);
        add(journal, noteBtns);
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
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Remove", (d, w) -> {
                        photo(slot).delete();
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
        if (req != PICK_PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;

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
                if (bitmap == null) throw new IOException("Invalid image");
                try (FileOutputStream out = new FileOutputStream(temp)) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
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

    // --- TAB 8: PROFILE ---
    private void profile() {
        heading("SETTINGS / 08", "Your space", "Adjust preferences and reminder schedules.");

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

        // Reminders & Notifications Section
        LinearLayout remCard = card(body);
        title(remCard, "Routine Reminders & Alarms");
        desc(remCard, "Set daily reminders for morning routine, workouts, and evening reset.");
        space(remCard, 8);
        button(remCard, "Test Notification Alert", false, () -> {
            Reminders.test(this);
            Toast.makeText(this, "Test notification sent", Toast.LENGTH_SHORT).show();
        });

        // Privacy Section
        LinearLayout privacy = card(body);
        title(privacy, "Privacy & Offline Security");
        desc(privacy, "Forma is 100% offline. Zero cloud uploads, zero tracking. All journal entries, schedules, and photos remain on this device.");
        space(privacy, 12);
        button(privacy, "Clear All Local Data", false, () -> new AlertDialog.Builder(this)
                .setTitle("Delete all local data?")
                .setMessage("This permanently clears habits, notes, weight history, schedules, and journal photos.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    for (String s : new String[]{"start", "current"}) {
                        File f = photo(s);
                        if (f.exists()) f.delete();
                    }
                    prefs.edit().clear().putString("start", LocalDate.now().toString()).commit();
                    Toast.makeText(this, "Local data cleared", Toast.LENGTH_LONG).show();
                    tab = "Schedule";
                    render();
                }).show());

        LinearLayout about = card(body);
        title(about, "About Forma");
        desc(about, "Version 1.2 · Automatic Schedule, Activity Analytics, Habit Tracking & Strength Companion.");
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
