// Thrown when no booking has the booking ID given
public class BookingNotFoundException extends BookingException {

    public BookingNotFoundException(String message) {
        super(message);
    }
}
