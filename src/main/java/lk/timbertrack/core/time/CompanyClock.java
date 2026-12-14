package lk.timbertrack.core.time;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** Business dates use Sri Lanka time (Asia/Colombo). Timestamps are stored in UTC. */
public final class CompanyClock {

    public static final ZoneId ZONE = ZoneId.of("Asia/Colombo");
    private static Clock clock = Clock.system(ZONE);

    private CompanyClock() {
    }

    public static LocalDate today() {
        return LocalDate.now(clock);
    }

    /** Tests only: fix "today". */
    public static void useClock(Clock testClock) {
        clock = testClock;
    }
}
