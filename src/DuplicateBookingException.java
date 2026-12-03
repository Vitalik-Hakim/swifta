// Thrown when a student already has a seat or a waitlist place on the shuttle
public class DuplicateBookingException extends BookingException {

    public DuplicateBookingException(String message) {
        super(message);
    }
}
