package com.forma.selfcare;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

final class Plan {
    static final String[] HABITS = {
        "Morning skincare",
        "Apply sunscreen",
        "Hydration (8 glasses)",
        "Movement or recovery",
        "Night skincare",
        "Wind down for sleep"
    };

    static final String[] HABIT_DETAILS = {
        "Gentle cleanser and moisturizer",
        "Broad-spectrum SPF 30+; reapply outdoors",
        "Track your daily water intake target",
        "Workout, walk or mobility routine",
        "Cleanse and moisturize before bed",
        "Make time for 7-9 hours of restorative sleep"
    };

    static final String[] MINDFUL_QUOTES = {
        "Progress is quiet, daily consistency.",
        "Nourish your body, respect your pace.",
        "Small positive choices compound into major strength.",
        "Rest is not laziness; it is essential recovery.",
        "Focus on how you feel, not just how you look.",
        "Show up for yourself today, one habit at a time.",
        "Consistency over perfection every single day."
    };

    static final int DEFAULT_WATER_GOAL = 8;

    static String getDailyQuote(LocalDate date) {
        int index = Math.abs(date.hashCode()) % MINDFUL_QUOTES.length;
        return MINDFUL_QUOTES[index];
    }

    static String title(int day) {
        switch (day) {
            case 1: return "Upper Body A";
            case 2: return "Lower Body + Core";
            case 4: return "Upper Body B";
            case 5: return "Lower Body + Core";
            default: return "Active Recovery & Mobility";
        }
    }

    static String[] exercises(int day, boolean gym) {
        switch (day) {
            case 1:
                return gym ? new String[]{
                    "Incline dumbbell press | 3 × 8–12",
                    "Lat pulldown | 3 × 8–12",
                    "Lateral raise | 2 × 12–15",
                    "Dumbbell curl | 2 × 10–12",
                    "Triceps pushdown | 2 × 10–12"
                } : new String[]{
                    "Wall or incline push-up | 3 × 6–12",
                    "Prone W raise | 3 × 8–12",
                    "Wall slide | 2 × 10",
                    "Knee or standard push-up | 2 × 6–10",
                    "Dead bug | 2 × 8 per side"
                };
            case 2:
                return gym ? new String[]{
                    "Squat or leg press | 3 × 8–12",
                    "Romanian deadlift | 3 × 8–12",
                    "Calf raise | 2 × 12–15",
                    "Plank | 3 × 20–30 sec"
                } : new String[]{
                    "Bodyweight squat | 3 × 8–12",
                    "Reverse lunge | 2 × 8 per side",
                    "Glute bridge | 3 × 10–15",
                    "Calf raise | 2 × 12–15",
                    "Plank | 2 × 20–30 sec"
                };
            case 4:
                return gym ? new String[]{
                    "Bench press | 3 × 8–12",
                    "Seated row | 3 × 8–12",
                    "Shoulder press | 2 × 8–12",
                    "Hammer curl | 2 × 10–12",
                    "Face pull | 2 × 12–15"
                } : new String[]{
                    "Incline or standard push-up | 3 × 6–12",
                    "Prone reverse snow angel | 3 × 8–12",
                    "Pike push-up (easy version) | 2 × 5–8",
                    "Bird dog | 2 × 8 per side",
                    "Side plank | 2 × 15–25 sec"
                };
            case 5:
                return gym ? new String[]{
                    "Leg press | 3 × 8–12",
                    "Reverse lunge | 2 × 8–12 per side",
                    "Leg curl | 3 × 10–12",
                    "Dead bug | 2 × 10 per side"
                } : new String[]{
                    "Split squat | 3 × 8 per side",
                    "Hip hinge | 3 × 10",
                    "Single-leg glute bridge | 2 × 8 per side",
                    "Calf raise | 2 × 15",
                    "Dead bug | 2 × 8 per side"
                };
            default:
                return new String[]{
                    "Easy walk | 10–30 minutes",
                    "Gentle mobility | 5–10 minutes",
                    "Rest as needed | No intensity target"
                };
        }
    }

    static int journeyDay(LocalDate start, LocalDate now) {
        return (int) Math.max(1, Math.min(90, ChronoUnit.DAYS.between(start, now) + 1));
    }

    static String phase(int day) {
        return day <= 7 ? "Phase 1: Build Foundation" :
               day <= 30 ? "Phase 2: Establish Habits" :
               day <= 60 ? "Phase 3: Develop Strength" : "Phase 4: Refine & Reflect";
    }

    static String protein(double kg) {
        return Math.round(kg * 1.4) + "–" + Math.round(kg * 1.8) + " g/day";
    }

    static int calculateStreak(SharedPreferences prefs, LocalDate today) {
        int streak = 0;
        LocalDate d = today;
        while (d != null) {
            int count = 0;
            for (int i = 0; i < HABITS.length; i++) {
                if (prefs.getBoolean("habit:" + d + ":" + i, false)) {
                    count++;
                }
            }
            if (count >= 4) {
                streak++;
                d = d.minusDays(1);
            } else if (d.equals(today)) {
                d = d.minusDays(1);
            } else {
                break;
            }
        }
        return streak;
    }
}
