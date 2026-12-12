package exe.gurbaksh.moderation;

import exe.gurbaksh.moderation.text.Text;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextTest {

    @Test
    void fillsPlaceholders() {
        assertEquals("Hello Steve", Text.fill("Hello {player}", Map.of("player", "Steve")));
    }

    @Test
    void unknownPlaceholdersStayUntouched() {
        assertEquals("{nope} Steve", Text.fill("{nope} {player}", Map.of("player", "Steve")));
    }

    @Test
    void valuesAreNeverExpandedTwice() {
        assertEquals("{staff} Alex", Text.fill("{reason} {staff}", Map.of("reason", "{staff}", "staff", "Alex")));
    }

    @Test
    void handlesRegexCharactersInValues() {
        assertEquals("cost $5 \\ done", Text.fill("{r}", Map.of("r", "cost $5 \\ done")));
    }

    @Test
    void stripsColourCodes() {
        assertEquals("Hi there", Text.strip("&#00B5FFHi &l&fthere"));
        assertEquals("", Text.strip(null));
    }
}
