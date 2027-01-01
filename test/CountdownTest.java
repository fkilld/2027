package app.yearleft;

import java.util.GregorianCalendar;
import java.util.TimeZone;

/** Run: javac -d build/test src/app/yearleft/Countdown.java test/CountdownTest.java && java -cp build/test app.yearleft.CountdownTest */
public class CountdownTest {
    private static final TimeZone ZONE = TimeZone.getTimeZone("Asia/Kolkata");

    public static void main(String[] args) {
        check(at(2027, 0, 1, 0, 0, 0), 2027, 365, 0, 0);
        check(at(2027, 0, 1, 12, 0, 0), 2027, 364, 12, 0);
        check(at(2027, 0, 1, 12, 0, 30), 2027, 364, 12, 0);
        check(at(2027, 6, 2, 0, 0, 0), 2027, 183, 0, 0);
        check(at(2027, 11, 31, 23, 59, 0), 2027, 0, 0, 1);
        check(at(2027, 11, 31, 23, 59, 59), 2027, 0, 0, 1);
        check(at(2028, 0, 1, 0, 0, 0), 2028, 366, 0, 0);
        Countdown start = at(2027, 0, 1, 0, 0, 0);
        expect(start.totalHours == 8760 && start.totalMinutes == 525600 && start.gone == 0f, "totals");
        expect(start.todayMinutes == 1440, "a whole day at midnight");
        expect(at(2027, 0, 1, 15, 18, 0).todayMinutes == 522, "minutes left today");
        expect(at(2027, 11, 31, 23, 59, 59).todayMinutes == 1, "last minute of the day");
        System.out.println("All countdown tests passed");
    }

    private static Countdown at(int year, int month, int day, int hour, int minute, int second) {
        GregorianCalendar calendar = new GregorianCalendar(ZONE);
        calendar.clear();
        calendar.set(year, month, day, hour, minute, second);
        return Countdown.at(calendar.getTimeInMillis(), ZONE);
    }

    private static void check(Countdown c, int year, int days, int hours, int minutes) {
        expect(c.year == year && c.days == days && c.hours == hours && c.minutes == minutes,
                "expected " + year + " " + days + "d " + hours + "h " + minutes + "m, got "
                        + c.year + " " + c.days + "d " + c.hours + "h " + c.minutes + "m");
    }

    private static void expect(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
