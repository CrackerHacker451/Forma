package com.forma.selfcare;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ScheduleEngine {

    public static class TimeBlock {
        public String id;
        public String title;
        public String category; // "Routine", "Study", "Train", "Care", "Rest"
        public String startTime; // "07:00"
        public String endTime;   // "07:30"
        public int durationMinutes;
        public boolean isCompleted;
        public boolean hasAlarm;

        public TimeBlock(String id, String title, String category, String startTime, String endTime, int durationMinutes, boolean isCompleted, boolean hasAlarm) {
            this.id = id;
            this.title = title;
            this.category = category;
            this.startTime = startTime;
            this.endTime = endTime;
            this.durationMinutes = durationMinutes;
            this.isCompleted = isCompleted;
            this.hasAlarm = hasAlarm;
        }

        public JSONObject toJsonObject() {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", id);
                obj.put("title", title);
                obj.put("category", category);
                obj.put("startTime", startTime);
                obj.put("endTime", endTime);
                obj.put("durationMinutes", durationMinutes);
                obj.put("isCompleted", isCompleted);
                obj.put("hasAlarm", hasAlarm);
                return obj;
            } catch (Exception e) {
                return new JSONObject();
            }
        }

        public static TimeBlock fromJsonObject(JSONObject obj) {
            try {
                return new TimeBlock(
                    obj.getString("id"),
                    obj.getString("title"),
                    obj.getString("category"),
                    obj.getString("startTime"),
                    obj.getString("endTime"),
                    obj.getInt("durationMinutes"),
                    obj.optBoolean("isCompleted", false),
                    obj.optBoolean("hasAlarm", false)
                );
            } catch (Exception e) {
                return null;
            }
        }
    }

    private static final String PREF_KEY_PREFIX = "schedule_blocks_";

    public static List<TimeBlock> generateAutoSchedule(Context context, LocalDate date) {
        List<TimeBlock> blocks = new ArrayList<>();
        int dayOfWeek = date.getDayOfWeek().getValue();
        boolean isGym = context.getSharedPreferences("forma_private", Context.MODE_PRIVATE).getBoolean("gym", false);
        String workoutTitle = Plan.title(dayOfWeek);

        blocks.add(new TimeBlock("tb_1", "Morning Reset & Skincare Routine", "Routine", "07:00", "07:30", 30, false, false));
        blocks.add(new TimeBlock("tb_2", "Hydration & Healthy Breakfast", "Routine", "07:30", "08:15", 45, false, false));
        blocks.add(new TimeBlock("tb_3", "Deep Study Block 1: Maths / Physics", "Study", "09:00", "10:30", 90, false, false));
        blocks.add(new TimeBlock("tb_4", "Active Recovery Break & Hydration", "Care", "10:30", "10:45", 15, false, false));
        blocks.add(new TimeBlock("tb_5", "Deep Study Block 2: Python / AI Concepts", "Study", "10:45", "12:15", 90, false, false));
        blocks.add(new TimeBlock("tb_6", "Nourishing Lunch & Rest", "Rest", "12:15", "13:30", 75, false, false));
        blocks.add(new TimeBlock("tb_7", "Technical Practice & Problem Solving", "Study", "14:00", "15:30", 90, false, false));
        blocks.add(new TimeBlock("tb_8", "Movement Session: " + workoutTitle + " (" + (isGym ? "Gym" : "Home") + ")", "Train", "17:00", "18:00", 60, false, false));
        blocks.add(new TimeBlock("tb_9", "Evening Refresh & Skincare", "Care", "18:30", "19:15", 45, false, false));
        blocks.add(new TimeBlock("tb_10", "Dinner & Relaxation", "Rest", "19:30", "20:30", 60, false, false));
        blocks.add(new TimeBlock("tb_11", "Daily Reflection & Sleep Preparation", "Routine", "21:30", "22:00", 30, false, false));

        saveSchedule(context, date, blocks);
        return blocks;
    }

    public static List<TimeBlock> getSchedule(Context context, LocalDate date) {
        SharedPreferences prefs = context.getSharedPreferences("forma_private", Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(PREF_KEY_PREFIX + date, null);
        if (jsonStr == null || jsonStr.isEmpty()) {
            return generateAutoSchedule(context, date);
        }
        List<TimeBlock> blocks = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                TimeBlock tb = TimeBlock.fromJsonObject(arr.getJSONObject(i));
                if (tb != null) blocks.add(tb);
            }
        } catch (Exception e) {
            return generateAutoSchedule(context, date);
        }
        return blocks;
    }

    public static void saveSchedule(Context context, LocalDate date, List<TimeBlock> blocks) {
        JSONArray arr = new JSONArray();
        for (TimeBlock tb : blocks) {
            arr.put(tb.toJsonObject());
        }
        context.getSharedPreferences("forma_private", Context.MODE_PRIVATE)
               .edit()
               .putString(PREF_KEY_PREFIX + date, arr.toString())
               .apply();
    }
}
