package com.shahta;

/** Дни недели в Майнкрафте и чёрная пятница. День 0 мира — понедельник. */
public final class Week {
    private Week() {}

    public static final String[] DAYS = {
            "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    };
    public static final int BLACK_FRIDAY_CHANCE = 20;   // процентов
    public static final int DISCOUNT = 30;              // скидка в процентах

    public static int day(long dayTime) {
        return (int) Math.floorMod(dayTime / 24000, 7L);
    }

    public static String time(long dayTime) {
        long t = Math.floorMod(dayTime + 6000, 24000L);
        return String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000);
    }

    /** Каждая пятница с шансом 20% становится чёрной. */
    public static boolean isBlackFriday(long seed, long dayTime) {
        if (day(dayTime) != 4) return false;
        long h = seed + (dayTime / 24000) * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return Math.floorMod(h, 100L) < BLACK_FRIDAY_CHANCE;
    }

    public static int price(int price, boolean blackFriday) {
        return blackFriday ? price * (100 - DISCOUNT) / 100 : price;
    }
}
