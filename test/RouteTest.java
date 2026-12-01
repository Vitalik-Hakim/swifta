import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Tests the fare and booking rules of the three route types
public class RouteTest {
    private Stop gate;
    private Stop madina;
    private Stop circle;

    @BeforeEach
    public void setUp() {
        gate = new Stop("S1", "Main Gate");
        madina = new Stop("S2", "Madina");
        circle = new Stop("S3", "Circle");
    }

    @Test
    public void campusLoopIsFree() {
        Route loop = new CampusLoop("R1", "Campus Loop", List.of(gate, madina));
        assertEquals(0.0, loop.calculateFare(madina));
    }

    @Test
    public void townRouteChargesByDropOffStop() {
        Map<Stop, Double> fares = new HashMap<>();
        fares.put(madina, 10.0);
        fares.put(circle, 15.0);
        Route town = new TownRoute("R2", "Town", List.of(madina, circle), fares);

        assertEquals(10.0, town.calculateFare(madina));
        assertEquals(15.0, town.calculateFare(circle));
    }

    @Test
    public void townRouteRejectsStopWithNoFare() {
        Map<Stop, Double> fares = new HashMap<>();
        fares.put(madina, 10.0);
        Route town = new TownRoute("R2", "Town", List.of(madina), fares);

        assertThrows(IllegalArgumentException.class, () -> town.calculateFare(circle));
    }

    @Test
    public void eventRouteIsFree() {
        Route event = new EventRoute("R3", "Event", List.of(gate), "Concert", 60);
        assertEquals(0.0, event.calculateFare(gate));
    }

    @Test
    public void campusLoopBookingOpenUntilDeparture() {
        Route loop = new CampusLoop("R1", "Campus Loop", List.of(gate));
        LocalDateTime departure = LocalDateTime.of(2026, 12, 1, 10, 0);

        assertTrue(loop.isBookingOpen(departure.minusMinutes(1), departure));
        assertFalse(loop.isBookingOpen(departure.plusMinutes(1), departure));
    }

    @Test
    public void eventRouteClosesBeforeDeparture() {
        Route event = new EventRoute("R3", "Event", List.of(gate), "Concert", 60);
        LocalDateTime departure = LocalDateTime.of(2026, 12, 1, 18, 0);

        assertTrue(event.isBookingOpen(departure.minusMinutes(61), departure));
        assertFalse(event.isBookingOpen(departure.minusMinutes(30), departure));
    }
}
