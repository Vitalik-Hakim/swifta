import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Sample routes and shuttles so the app has something to show.
// The fares are made-up example prices, not real ones.
public class SampleData {

    public static void addShuttles(ShuttleScheduler scheduler) {
        Stop gate = new Stop("S1", "Main Gate");
        Stop engineering = new Stop("S2", "Engineering Block");
        Stop hostels = new Stop("S3", "Hostels");
        Stop madina = new Stop("S4", "Madina");
        Stop mall = new Stop("S5", "Accra Mall");
        Stop circle = new Stop("S6", "Circle");
        Stop conference = new Stop("S7", "Accra Conference Centre");

        Route campusLoop = new CampusLoop("R1", "Campus Loop", List.of(gate, engineering, hostels));

        Map<Stop, Double> fares = new HashMap<>();
        fares.put(madina, 20.0);
        fares.put(mall, 25.0);
        fares.put(circle, 30.0);
        Route townRoute = new TownRoute("R2", "Ashesi to Town", List.of(madina, mall, circle), fares);

        Route eventRoute = new EventRoute("R3", "Career Fair Shuttle", List.of(gate, conference),
                "Career Fair", 120);

        LocalDateTime now = LocalDateTime.now();
        // Small capacities so the waitlist is easy to see in a demo
        scheduler.addShuttle(new Shuttle("SH1", 3, now.plusHours(2), campusLoop));
        scheduler.addShuttle(new Shuttle("SH2", 2, now.plusHours(4), townRoute));
        scheduler.addShuttle(new Shuttle("SH3", 5, now.plusDays(1), townRoute));
        scheduler.addShuttle(new Shuttle("SH4", 4, now.plusDays(2), eventRoute));
    }
}
