import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Tests booking, cancelling, the waitlist and saving/loading
public class ShuttleSchedulerTest {
    private ShuttleScheduler scheduler;
    private Shuttle townShuttle;   // 1 seat, so it fills up easily
    private Shuttle eventShuttle;  // leaves in 30 minutes, bookings close 60 minutes before
    private Stop gate;
    private Stop madina;
    private Student ama;
    private Student kofi;
    private Student esi;

    @BeforeEach
    public void setUp() {
        gate = new Stop("S1", "Main Gate");
        madina = new Stop("S2", "Madina");

        Map<Stop, Double> fares = new HashMap<>();
        fares.put(gate, 0.0);
        fares.put(madina, 12.5);
        Route town = new TownRoute("R1", "Town", List.of(gate, madina), fares);
        Route event = new EventRoute("R2", "Event", List.of(gate), "Concert", 60);

        townShuttle = new Shuttle("SH1", 1, LocalDateTime.now().plusHours(5), town);
        eventShuttle = new Shuttle("SH2", 10, LocalDateTime.now().plusMinutes(30), event);

        scheduler = new ShuttleScheduler();
        scheduler.addShuttle(townShuttle);
        scheduler.addShuttle(eventShuttle);

        ama = new Student("1", "Ama", "ama@ashesi.edu.gh");
        kofi = new Student("2", "Kofi", "kofi@ashesi.edu.gh");
        esi = new Student("3", "Esi", "esi@ashesi.edu.gh");
    }

    @Test
    public void bookGivesConfirmedSeatAndFare() throws Exception {
        Booking b = scheduler.book(ama, townShuttle, madina);

        assertEquals("CONFIRMED", b.getStatus());
        assertEquals(12.5, b.getFare());
        assertTrue(scheduler.getPassengers(townShuttle).contains(ama));
    }

    @Test
    public void bookOnFullShuttleJoinsWaitlist() throws Exception {
        scheduler.book(ama, townShuttle, gate);
        Booking b = scheduler.book(kofi, townShuttle, gate);

        assertEquals("WAITLISTED", b.getStatus());
        assertFalse(scheduler.getPassengers(townShuttle).contains(kofi));
        assertTrue(townShuttle.getWaitlist().contains(kofi));
    }

    @Test
    public void duplicateBookingIsRejected() throws Exception {
        scheduler.book(ama, townShuttle, gate);
        assertThrows(DuplicateBookingException.class, () -> scheduler.book(ama, townShuttle, gate));
    }

    @Test
    public void bookingAfterEventClosingTimeIsRejected() throws Exception {
        assertThrows(BookingClosedException.class, () -> scheduler.book(ama, eventShuttle, gate));
    }

    @Test
    public void cancelPromotesNextStudentOnWaitlist() throws Exception {
        Booking first = scheduler.book(ama, townShuttle, gate);
        Booking second = scheduler.book(kofi, townShuttle, gate);
        Booking third = scheduler.book(esi, townShuttle, gate);

        scheduler.cancel(first.getBookingId());

        assertEquals("CANCELLED", first.getStatus());
        assertEquals("CONFIRMED", second.getStatus()); // Kofi was first on the waitlist
        assertEquals("WAITLISTED", third.getStatus());
        assertTrue(scheduler.getPassengers(townShuttle).contains(kofi));
    }

    @Test
    public void cancelWaitlistedBookingRemovesFromWaitlist() throws Exception {
        scheduler.book(ama, townShuttle, gate);
        Booking waiting = scheduler.book(kofi, townShuttle, gate);

        scheduler.cancel(waiting.getBookingId());

        assertEquals("CANCELLED", waiting.getStatus());
        assertTrue(townShuttle.getWaitlist().isEmpty());
    }

    @Test
    public void cancelFreesSeatWhenNobodyIsWaiting() throws Exception {
        Booking b = scheduler.book(ama, townShuttle, gate);
        scheduler.cancel(b.getBookingId());
        assertTrue(townShuttle.hasFreeSeat());
    }

    @Test
    public void cancelUnknownBookingIdFails() throws Exception {
        assertThrows(BookingNotFoundException.class, () -> scheduler.cancel("B999"));
    }

    @Test
    public void cancelTwiceFails() throws Exception {
        Booking b = scheduler.book(ama, townShuttle, gate);
        scheduler.cancel(b.getBookingId());
        assertThrows(BookingException.class, () -> scheduler.cancel(b.getBookingId()));
    }

    @Test
    public void studentCanRebookAfterCancelling() throws Exception {
        Booking b = scheduler.book(ama, townShuttle, gate);
        scheduler.cancel(b.getBookingId());

        Booking again = scheduler.book(ama, townShuttle, gate);
        assertEquals("CONFIRMED", again.getStatus());
    }

    @Test
    public void saveThenLoadGivesSameSeatsAndWaitlist(@TempDir File folder) throws Exception {
        scheduler.book(ama, townShuttle, madina);
        scheduler.book(kofi, townShuttle, gate);
        scheduler.book(esi, townShuttle, gate);
        String path = new File(folder, "bookings.csv").getPath();
        scheduler.saveToFile(path);

        // A fresh scheduler with the same (empty) shuttles
        ShuttleScheduler fresh = new ShuttleScheduler();
        Route town = townShuttle.getRoute();
        Shuttle freshShuttle = new Shuttle("SH1", 1, townShuttle.getDepartureTime(), town);
        fresh.addShuttle(freshShuttle);
        fresh.loadFromFile(path);

        assertEquals(1, freshShuttle.getPassengers().size());
        assertEquals("Ama", freshShuttle.getPassengers().get(0).getName());
        assertEquals(2, freshShuttle.getWaitlist().size());
        assertEquals("Kofi", freshShuttle.getWaitlist().peek().getName()); // order kept
    }

    @Test
    public void waitlistKeepsItsOrderAfterSaveAndLoad(@TempDir File folder) throws Exception {
        // Fill the 1-seat shuttle, then put 15 students on the waitlist
        scheduler.book(ama, townShuttle, gate);
        for (int i = 1; i <= 15; i++) {
            scheduler.book(new Student("W" + i, "Waiting" + i, "w" + i + "@ashesi.edu.gh"), townShuttle, gate);
        }
        String path = new File(folder, "bookings.csv").getPath();
        scheduler.saveToFile(path);

        ShuttleScheduler fresh = new ShuttleScheduler();
        Shuttle freshShuttle = new Shuttle("SH1", 1, townShuttle.getDepartureTime(), townShuttle.getRoute());
        fresh.addShuttle(freshShuttle);
        fresh.loadFromFile(path);

        for (int i = 1; i <= 15; i++) {
            assertEquals("Waiting" + i, freshShuttle.getWaitlist().poll().getName());
        }
    }

    @Test
    public void allBookingExceptionsShareOneParent() {
        // The GUI catches BookingException, so every rule-breaking exception must extend it
        assertTrue(new ShuttleFullException("x") instanceof BookingException);
        assertTrue(new DuplicateBookingException("x") instanceof BookingException);
        assertTrue(new BookingNotFoundException("x") instanceof BookingException);
        assertTrue(new BookingClosedException("x") instanceof BookingException);
    }

    @Test
    public void sampleBookingsFileLoads() throws Exception {
        // Checks the demo data in sample-bookings.csv (run from the project folder)
        ShuttleScheduler withSamples = new ShuttleScheduler();
        SampleData.addShuttles(withSamples);
        withSamples.loadFromFile("sample-bookings.csv");

        Shuttle sh1 = withSamples.getShuttles().get(0);
        assertFalse(sh1.hasFreeSeat());
        assertEquals("Yaw Asante", sh1.getWaitlist().peek().getName());
        assertEquals(6, withSamples.getAllBookings().size());
    }
}
