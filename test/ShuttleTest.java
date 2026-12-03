import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Tests seats and the first-come, first-served waitlist
public class ShuttleTest {
    private Shuttle shuttle;
    private Student ama;
    private Student kofi;
    private Student esi;

    @BeforeEach
    public void setUp() {
        Stop gate = new Stop("S1", "Main Gate");
        Route loop = new CampusLoop("R1", "Campus Loop", List.of(gate));
        shuttle = new Shuttle("SH1", 1, LocalDateTime.now().plusHours(3), loop);
        ama = new Student("1", "Ama", "ama@ashesi.edu.gh");
        kofi = new Student("2", "Kofi", "kofi@ashesi.edu.gh");
        esi = new Student("3", "Esi", "esi@ashesi.edu.gh");
    }

    @Test
    public void hasFreeSeatUntilFull() throws Exception {
        assertTrue(shuttle.hasFreeSeat());
        shuttle.addPassenger(ama);
        assertFalse(shuttle.hasFreeSeat());
    }

    @Test
    public void addPassengerToFullShuttleFails() throws Exception {
        shuttle.addPassenger(ama);
        assertThrows(ShuttleFullException.class, () -> shuttle.addPassenger(kofi));
    }

    @Test
    public void removePassengerPromotesFirstOnWaitlist() throws Exception {
        shuttle.addPassenger(ama);
        shuttle.joinWaitlist(kofi);
        shuttle.joinWaitlist(esi);

        Student promoted = shuttle.removePassenger(ama);

        assertEquals(kofi, promoted); // first come, first served
        assertTrue(shuttle.getPassengers().contains(kofi));
        assertEquals(1, shuttle.getWaitlist().size());
        assertEquals(esi, shuttle.getWaitlist().peek());
    }

    @Test
    public void removePassengerWithEmptyWaitlistReturnsNull() throws Exception {
        shuttle.addPassenger(ama);
        assertNull(shuttle.removePassenger(ama));
        assertTrue(shuttle.hasFreeSeat());
    }

    @Test
    public void removePassengerWhoIsNotOnShuttleFails() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> shuttle.removePassenger(ama));
    }
}
