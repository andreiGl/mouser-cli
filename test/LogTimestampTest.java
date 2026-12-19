import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

public class LogTimestampTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        assertLogMessage(
                "2026-12-19T07:30:15.123Z",
                ZoneId.of("Europe/Kyiv"),
                "[2026-12-19T09:30:15.123+02:00] VPN ping failed for host with exit code 2",
                "Local date, time, and UTC offset"
        );
        assertLogMessage(
                "2026-12-19T07:30:15.123Z",
                ZoneOffset.UTC,
                "[2026-12-19T07:30:15.123Z] VPN ping failed for host with exit code 2",
                "UTC timestamp"
        );
        testStatusChangeLogging();
        System.out.println("LogTimestampTest: " + assertions + " assertions passed");
    }

    private static void assertLogMessage(String instant, ZoneId zone, String expected, String label) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
            Mouser.log(Clock.fixed(Instant.parse(instant), zone), "VPN ping failed for host with exit code 2");
        } finally {
            System.setOut(original);
        }
        assertEquals(expected, bytes.toString(StandardCharsets.UTF_8).trim(), label);
    }

    private static void testStatusChangeLogging() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-19T07:30:15.123Z"), ZoneOffset.UTC);
        String timestamp = "[2026-12-19T07:30:15.123Z] ";
        String success = "VPN ping succeeded for host";
        String failure = "VPN ping failed for host with exit code 2";

        assertEquals(timestamp + success, captureStatus(null, success, clock), "First success");
        assertEquals("", captureStatus(success, success, clock), "Repeated success");
        assertEquals(timestamp + failure, captureStatus(success, failure, clock), "Changed failure");
        assertEquals("", captureStatus(failure, failure, clock), "Repeated failure");
    }

    private static String captureStatus(String previous, String next, Clock clock) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try {
            System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
            String result = Mouser.reportVPNStatus(previous, next, clock);
            assertEquals(next, result, "Current VPN status");
        } finally {
            System.setOut(original);
        }
        return bytes.toString(StandardCharsets.UTF_8).trim();
    }

    private static void assertEquals(String expected, String actual, String label) {
        assertions++;
        if (!expected.equals(actual)) {
            throw new AssertionError(label + ": expected " + expected + ", got " + actual);
        }
    }
}
