# Collection Rationale – Swifta Transport

This explains which Java collection we used in each place, and why.
"n" means the number of items in the collection.

| Where | Collection | Why we chose it |
|---|---|---|
| `ShuttleScheduler.bookings` | `Map<String, Booking>` (a `LinkedHashMap`) | We always look a booking up by its ID (to cancel it or find it). A map finds it directly from the ID, so we don't loop through every booking. We use `LinkedHashMap` instead of `HashMap` because it remembers the order bookings were made in. |
| `Shuttle.waitlist` | `Queue<Student>` (a `LinkedList`) | The waitlist is first-come, first-served. A queue adds students at the back and `poll()` takes the one at the front, which is exactly that rule. Both are fast, whatever the length of the queue. |
| `Shuttle.passengers` | `List<Student>` (an `ArrayList`) | We need the passengers in the order they got their seats, to show the passenger list. A shuttle only holds a few dozen people, so a simple list is enough. |
| `ShuttleScheduler.shuttles` | `List<Shuttle>` (an `ArrayList`) | A short list of trips that we add to and loop through to show or search. |
| `Route.getStops()` | `List<Stop>` | A route visits its stops in a fixed order, and a list keeps that order. |
| `TownRoute.fares` | `Map<Stop, Double>` | The fare depends on the drop-off stop, so the map goes straight from a stop to its price. |

## Efficiency

- **Finding a booking by ID** (`cancel`, `getBooking`): a map does this in roughly constant time. A list would mean checking every booking one by one (time grows with n).
- **Joining the waitlist and promoting the next student:** `add()` and `poll()` on the queue take constant time.
- **Looking up a fare:** one map lookup, no matter how many stops there are.
- **Where we accept slower code, and why it is fine:**
  - Checking for a duplicate booking loops through all bookings (grows with n).
  - Removing one passenger or one waitlisted student from the middle of a list or queue also grows with n.
  - A campus shuttle has a few dozen seats and a short waitlist, and these happen only when a student clicks a button. The simple loop is easier to read and explain than extra data structures.

## A bug the rationale helped us find

At first `bookings` was a plain `HashMap`. A `HashMap` does not keep any order, so saving the bookings to a file wrote them in a mixed-up order. When the file was loaded back, the waitlist came out in the wrong order, which is unfair to students who joined first. Switching to `LinkedHashMap` keeps the order bookings were made in. The test `waitlistKeepsItsOrderAfterSaveAndLoad` checks this.

## Alternatives we considered

- **`ArrayList` for the waitlist:** works, but removing the first item means shifting every other item along. A queue says what we mean (front of the line goes first).
- **`TreeMap` for bookings:** keeps IDs sorted, but we never need them sorted, and it is slower for lookups than a `HashMap`.
- **`Set<Student>` for passengers:** would stop duplicates automatically, but a set has no order, so we could not show passengers in boarding order. We check for duplicates in `ShuttleScheduler.book()` instead.
