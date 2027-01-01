package app.yearleft;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Time left in the current year, rounded up to the minute. Plain Java so it can be tested on a PC. */
final class Countdown {
    final int year;
    final int days;
    final int hours;
    final int minutes;
    final long totalHours;
    final long totalMinutes;
    /** Minutes until the next midnight. */
    final int todayMinutes;
    /** Fraction of the year already gone, 0 to 1. */
    final float gone;
    final long endMillis;

    private Countdown(long now, TimeZone zone) {
        Calendar calendar = new GregorianCalendar(zone, Locale.US);
        calendar.setTimeInMillis(now);
        year = calendar.get(Calendar.YEAR);
        calendar.clear();
        calendar.set(year, Calendar.JANUARY, 1);
        long start = calendar.getTimeInMillis();
        calendar.clear();
        calendar.set(year + 1, Calendar.JANUARY, 1);
        endMillis = calendar.getTimeInMillis();

        totalMinutes = (endMillis - now + 59999) / 60000;
        totalHours = totalMinutes / 60;
        days = (int) (totalMinutes / 1440);
        hours = (int) (totalMinutes % 1440 / 60);
        minutes = (int) (totalMinutes % 60);
        gone = (float) ((double) (now - start) / (endMillis - start));

        calendar.setTimeInMillis(now);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        todayMinutes = (int) ((calendar.getTimeInMillis() - now + 59999) / 60000);
    }

    static Countdown at(long now, TimeZone zone) {
        return new Countdown(now, zone);
    }

    static Countdown now() {
        return at(System.currentTimeMillis(), TimeZone.getDefault());
    }
}
