// Thrown when the route no longer takes bookings for this trip,
// for example an event shuttle inside its closing time
public class BookingClosedException extends BookingException {

    public BookingClosedException(String message) {
        super(message);
    }
}
