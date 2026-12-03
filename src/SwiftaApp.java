import java.io.File;
import java.io.IOException;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

// The Swifta Transport window: three tabs
//   1. Routes and Trips  - browse trips and book a seat
//   2. My Bookings       - see and cancel your bookings
//   3. Coordinator       - passenger list and waitlist for a trip
public class SwiftaApp extends Application {

    private static final String SAVE_FILE = "bookings.csv";
    private static final String SAMPLE_FILE = "sample-bookings.csv";

    private ShuttleScheduler scheduler = new ShuttleScheduler();

    // Student details (shared by all tabs, there are no accounts)
    private TextField idField = new TextField();
    private TextField nameField = new TextField();
    private TextField emailField = new TextField();

    // Tab 1
    private ListView<Shuttle> tripList = new ListView<>();
    private ComboBox<Stop> stopBox = new ComboBox<>();
    private Label tripDetails = new Label("Pick a trip");
    private Label fareLabel = new Label("");

    // Tab 2
    private ListView<Booking> bookingList = new ListView<>();

    // Tab 3
    private ComboBox<Shuttle> coordinatorBox = new ComboBox<>();
    private ListView<Student> passengerList = new ListView<>();
    private ListView<Student> waitlistList = new ListView<>();

    @Override
    public void start(Stage stage) {
        SampleData.addShuttles(scheduler);
        loadSavedBookings();

        BorderPane root = new BorderPane();
        root.setTop(buildStudentBar());
        root.setCenter(buildTabs());

        tripList.getItems().setAll(scheduler.getShuttles());
        coordinatorBox.getItems().setAll(scheduler.getShuttles());

        stage.setTitle("Swifta Transport");
        stage.setScene(new Scene(root, 800, 520));
        stage.show();
    }

    // Save the bookings when the window closes
    @Override
    public void stop() {
        try {
            scheduler.saveToFile(SAVE_FILE);
        } catch (IOException e) {
            System.out.println("Could not save bookings: " + e.getMessage());
        }
    }

    // Loads the bookings saved last time. On the very first run there are none,
    // so it loads the sample bookings instead.
    private void loadSavedBookings() {
        String file = SAVE_FILE;
        if (!new File(file).exists()) {
            file = SAMPLE_FILE;
        }
        if (!new File(file).exists()) {
            return;
        }
        try {
            scheduler.loadFromFile(file);
        } catch (IOException | RuntimeException e) {
            showError("Could not load saved bookings: " + e.getMessage());
        }
    }

    // ---------- Layout ----------

    private HBox buildStudentBar() {
        idField.setPromptText("Student ID");
        nameField.setPromptText("Name");
        emailField.setPromptText("Email");

        HBox bar = new HBox(10, new Label("You:"), idField, nameField, emailField);
        bar.setPadding(new Insets(10));
        return bar;
    }

    private TabPane buildTabs() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().add(new Tab("Routes and Trips", buildTripsTab()));
        tabs.getTabs().add(new Tab("My Bookings", buildMyBookingsTab()));
        tabs.getTabs().add(new Tab("Coordinator", buildCoordinatorTab()));
        return tabs;
    }

    private VBox buildTripsTab() {
        Button bookButton = new Button("Book a seat");
        bookButton.setOnAction(e -> bookSeat());

        // When a trip is picked, show its stops and details
        tripList.getSelectionModel().selectedItemProperty().addListener((obs, oldTrip, newTrip) -> {
            stopBox.getItems().clear();
            if (newTrip != null) {
                stopBox.getItems().setAll(newTrip.getRoute().getStops());
                stopBox.getSelectionModel().selectFirst();
            }
            showTripDetails();
        });
        // When a drop-off stop is picked, show its fare
        stopBox.getSelectionModel().selectedItemProperty().addListener((obs, oldStop, newStop) -> showFare());
        stopBox.setPromptText("Drop-off stop");

        VBox box = new VBox(10, new Label("Upcoming trips"), tripList, tripDetails,
                new HBox(10, new Label("Get off at:"), stopBox, fareLabel, bookButton));
        box.setPadding(new Insets(10));
        return box;
    }

    private VBox buildMyBookingsTab() {
        Button showButton = new Button("Show my bookings");
        showButton.setOnAction(e -> showMyBookings());
        Button cancelButton = new Button("Cancel selected booking");
        cancelButton.setOnAction(e -> cancelSelectedBooking());

        VBox box = new VBox(10, new Label("Bookings for the student ID entered above"),
                bookingList, new HBox(10, showButton, cancelButton));
        box.setPadding(new Insets(10));
        return box;
    }

    private VBox buildCoordinatorTab() {
        coordinatorBox.setPromptText("Choose a trip");
        coordinatorBox.setOnAction(e -> showCoordinatorLists());
        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> showCoordinatorLists());

        VBox passengers = new VBox(5, new Label("Passengers"), passengerList);
        VBox waitlist = new VBox(5, new Label("Waitlist (first in line at the top)"), waitlistList);

        VBox box = new VBox(10, new HBox(10, coordinatorBox, refreshButton),
                new HBox(10, passengers, waitlist));
        box.setPadding(new Insets(10));
        return box;
    }

    // ---------- Actions ----------

    private void bookSeat() {
        Shuttle trip = tripList.getSelectionModel().getSelectedItem();
        Stop stop = stopBox.getValue();
        if (trip == null || stop == null) {
            showError("Please pick a trip and a drop-off stop first.");
            return;
        }
        try {
            Student student = readStudent();
            Booking booking = scheduler.book(student, trip, stop);
            if (booking.getStatus().equals("WAITLISTED")) {
                showInfo("The shuttle is full, so you are on the waitlist.\nBooking ID: " + booking.getBookingId());
            } else {
                showInfo("Seat booked!\nBooking ID: " + booking.getBookingId()
                        + "\nFare: GHS " + booking.getFare());
            }
        } catch (BookingException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
        refreshScreens();
    }

    private void cancelSelectedBooking() {
        Booking booking = bookingList.getSelectionModel().getSelectedItem();
        if (booking == null) {
            showError("Please pick a booking to cancel.");
            return;
        }
        try {
            scheduler.cancel(booking.getBookingId());
            showInfo("Booking " + booking.getBookingId() + " cancelled.");
        } catch (BookingException e) {
            showError(e.getMessage());
        }
        refreshScreens();
    }

    // ---------- Updating what is on screen ----------

    private void refreshScreens() {
        tripList.refresh();
        showTripDetails();
        showMyBookings();
        showCoordinatorLists();
    }

    private void showTripDetails() {
        Shuttle trip = tripList.getSelectionModel().getSelectedItem();
        if (trip == null) {
            tripDetails.setText("Pick a trip");
            return;
        }
        int seatsLeft = trip.getCapacity() - trip.getPassengers().size();
        tripDetails.setText("Seats left: " + seatsLeft + " of " + trip.getCapacity()
                + "   Waiting: " + trip.getWaitlist().size());
        showFare();
    }

    private void showFare() {
        Shuttle trip = tripList.getSelectionModel().getSelectedItem();
        Stop stop = stopBox.getValue();
        if (trip == null || stop == null) {
            fareLabel.setText("");
        } else {
            fareLabel.setText("Fare: GHS " + trip.getRoute().calculateFare(stop));
        }
    }

    private void showMyBookings() {
        String id = idField.getText().trim();
        bookingList.getItems().clear();
        for (Booking b : scheduler.getAllBookings()) {
            if (b.getStudent().getStudentId().equals(id)) {
                bookingList.getItems().add(b);
            }
        }
    }

    private void showCoordinatorLists() {
        Shuttle trip = coordinatorBox.getValue();
        passengerList.getItems().clear();
        waitlistList.getItems().clear();
        if (trip != null) {
            passengerList.getItems().setAll(scheduler.getPassengers(trip));
            waitlistList.getItems().setAll(trip.getWaitlist());
        }
    }

    // ---------- Helpers ----------

    private Student readStudent() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        if (id.isEmpty() || name.isEmpty() || email.isEmpty()) {
            throw new IllegalArgumentException("Please enter your student ID, name and email at the top.");
        }
        if (!email.contains("@")) {
            throw new IllegalArgumentException("That email does not look right.");
        }
        return new Student(id, name, email);
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }

    private void showInfo(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
