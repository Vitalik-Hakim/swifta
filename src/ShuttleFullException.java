// Thrown when a seat is added to a shuttle that has no free seats
public class ShuttleFullException extends BookingException {

    public ShuttleFullException(String message) {
        super(message);
    }
}
