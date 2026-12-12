package exe.gurbaksh.moderation;

import exe.gurbaksh.moderation.text.TimeUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeUtilTest {

    @Test
    void parsesCombinedUnits() {
        assertEquals(36L * 60 * 60 * 1000, TimeUtil.parse("1d12h"));
        assertEquals(30L * 24 * 60 * 60 * 1000, TimeUtil.parse("1mo"));
        assertEquals(60_000L, TimeUtil.parse("1M"));
    }

    @Test
    void rejectsInvalidInput() {
        assertEquals(-1, TimeUtil.parse("abc"));
        assertEquals(-1, TimeUtil.parse("10"));
        assertEquals(-1, TimeUtil.parse("0s"));
        assertEquals(-1, TimeUtil.parse(""));
        assertEquals(-1, TimeUtil.parse(null));
    }

    @Test
    void rejectsOverflow() {
        assertEquals(-1, TimeUtil.parse("99999999999999y"));
    }

    @Test
    void formatsDurations() {
        assertEquals("0s", TimeUtil.format(500));
        assertEquals("1d 1h 1m", TimeUtil.format(((24 + 1) * 60 + 1) * 60_000L + 1000));
        assertEquals("45s", TimeUtil.format(45_000));
    }
}
