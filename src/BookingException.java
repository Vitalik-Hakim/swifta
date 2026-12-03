// Parent class for every booking rule a student can break.
// The GUI catches this one type and shows the message to the student.
public class BookingException extends Exception {

    public BookingException(String message) {
        super(message);
    }
}
