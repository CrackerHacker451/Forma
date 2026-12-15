package com.forma.selfcare;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ActivityTracker {

    public static class ActivityEvent {
        public String id;
        public String category; // "Study", "Train", "Care", "Habit", "Hydration", "Routine"
        public String title;
        public int durationMinutes;
        public long timestamp;

        public ActivityEvent(String id, String category, String title, int durationMinutes, long timestamp) {
            this.id = id;
            this.category = category;
            this.title = title;
            this.durationMinutes = durationMinutes;
            this.timestamp = timestamp;
        }

        public JSONObject toJsonObject() {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", id);
                obj.put("category", category);
                obj.put("title", title);
                obj.put("durationMinutes", durationMinutes);
                obj.put("timestamp", timestamp);
                return obj;
            } catch (Exception e) {
                return new JSONObject();
            }
        }

        public static ActivityEvent fromJsonObject(JSONObject obj) {
            try {
                return new ActivityEvent(
                    obj.getString("id"),
                    obj.getString("category"),
                    obj.getString("title"),
                    obj.getInt("durationMinutes"),
                    obj.getLong("timestamp")
                );
            } catch (Exception e) {
                return null;
            }
        }
    }

    private static final String PREF_LOG_PREFIX = "activity_log_";

    public static void logActivity(Context context, LocalDate date, String category, String title, int durationMinutes) {
        SharedPreferences prefs = context.getSharedPreferences("forma_private", Context.MODE_PRIVATE);
        List<ActivityEvent> events = getDailyActivities(context, date);
        String id = "act_" + System.currentTimeMillis();
        events.add(new ActivityEvent(id, category, title, durationMinutes, System.currentTimeMillis()));

        JSONArray arr = new JSONArray();
        for (ActivityEvent ev : events) {
            arr.put(ev.toJsonObject());
        }
        prefs.edit().putString(PREF_LOG_PREFIX + date, arr.toString()).apply();
    }

    public static List<ActivityEvent> getDailyActivities(Context context, LocalDate date) {
        SharedPreferences prefs = context.getSharedPreferences("forma_private", Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(PREF_LOG_PREFIX + date, null);
        List<ActivityEvent> events = new ArrayList<>();
        if (jsonStr != null && !jsonStr.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(jsonStr);
                for (int i = 0; i < arr.length(); i++) {
                    ActivityEvent ev = ActivityEvent.fromJsonObject(arr.getJSONObject(i));
                    if (ev != null) events.add(ev);
                }
            } catch (Exception ignored) {}
        }
        return events;
    }

    public static int getTotalCategoryMinutes(Context context, LocalDate date, String category) {
        List<ActivityEvent> events = getDailyActivities(context, date);
        int total = 0;
        for (ActivityEvent ev : events) {
            if (ev.category.equalsIgnoreCase(category)) {
                total += ev.durationMinutes;
            }
        }
        return total;
    }

    public static int calculateAdherenceScore(Context context, LocalDate date) {
        List<ScheduleEngine.TimeBlock> schedule = ScheduleEngine.getSchedule(context, date);
        if (schedule == null || schedule.isEmpty()) return 0;
        int completedCount = 0;
        for (ScheduleEngine.TimeBlock tb : schedule) {
            if (tb.isCompleted) completedCount++;
        }
        return (int) Math.round((completedCount * 100.0) / schedule.size());
    }

    public static String generateAnalyticsSummary(Context context, LocalDate date) {
        int adherence = calculateAdherenceScore(context, date);
        int studyMins = getTotalCategoryMinutes(context, date, "Study");
        int workoutMins = getTotalCategoryMinutes(context, date, "Train");
        int waterIntake = context.getSharedPreferences("forma_private", Context.MODE_PRIVATE).getInt("water:" + date, 0);

        StringBuilder sb = new StringBuilder();
        if (adherence >= 80) {
            sb.append("⚡ High Schedule Adherence (").append(adherence).append("%). Excellent execution across study and fitness blocks!\n");
        } else if (adherence >= 50) {
            sb.append("📈 Moderate Schedule Progress (").append(adherence).append("%). Finish remaining study & movement tasks to hit your target.\n");
        } else {
            sb.append("🌱 Focus & Routine Building (").append(adherence).append("%). Complete 1-2 blocks to establish strong daily momentum.\n");
        }

        sb.append("• Total Study Focus Logged: ").append(studyMins).append(" mins (").append(String.format(Locale.ENGLISH, "%.1f", studyMins / 60.0)).append(" hrs)\n");
        sb.append("• Total Movement Logged: ").append(workoutMins).append(" mins\n");
        sb.append("• Daily Hydration Level: ").append(waterIntake).append(" / ").append(Plan.DEFAULT_WATER_GOAL).append(" glasses");

        return sb.toString();
    }
}
