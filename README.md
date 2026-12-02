# Hotel Booking Service

A REST API for hotel discovery, owner onboarding, room booking, payment and cancellation.

Built using Java 17, Spring Boot, Spring Data JPA, Hibernate, H2 and Mockito.

## How to run

Requires Java 17 and Maven.

```bash
mvn spring-boot:run
```

Open http://localhost:8080/ to check if the application is running.

To run the tests:

```bash
mvn test
```

## Features implemented

- Owner registration and adding multiple properties under the same owner.
- Hotel search by city, locality, dates, guests, price, star rating and amenities.
- Room availability check and prevention of overbooking.
- Booking, payment using CARD, UPI or WALLET, cancellation and refund.
- Inventory release on cancellation or payment failure.
- Input validation, error handling and tests for the main booking flows.

## API testing

Run the commands in order. Replace `OWNER_ID`, `PROPERTY_ID` and `BOOKING_ID` with the IDs returned by the APIs. Use future dates for booking.

### Application Manual Testing

### Create owner

```bash
curl -X POST http://localhost:8080/api/owners \
  -H 'Content-Type: application/json' \
  -d '{"name":"Royal Hotels"}'
```

### Add property

```bash
curl -X POST http://localhost:8080/api/properties \
  -H 'Content-Type: application/json' \
  -d '{
    "ownerId":"OWNER_ID",
    "name":"Royal Grand Hotel",
    "city":"Bangalore",
    "locality":"Whitefield",
    "stars":4,
    "amenities":["wifi","pool"],
    "rooms":[{"type":"DELUXE","capacity":2,"count":1,"price":2500}]
  }'
```

Repeat with the same owner ID and a different property name to add another property.

### Search properties

```bash
curl 'http://localhost:8080/api/properties?checkIn=2027-06-10&checkOut=2027-06-12&guests=2'
```

Search with filters:

```bash
curl 'http://localhost:8080/api/properties?city=Bangalore&locality=Whitefield&checkIn=2027-06-10&checkOut=2027-06-12&guests=2&minPrice=1000&maxPrice=3000&minStars=4&amenities=wifi,pool'
```

### Create booking

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{
    "propertyId":"PROPERTY_ID",
    "roomType":"DELUXE",
    "checkIn":"2027-06-10",
    "checkOut":"2027-06-12",
    "guests":2
  }'
```

The booking is created with status `PENDING_PAYMENT` and amount 5000. Repeating this request before cancellation or payment failure returns HTTP 409 since only one room is available.

### Get booking

```bash
curl http://localhost:8080/api/bookings/BOOKING_ID
```

### Make payment

```bash
curl -X POST http://localhost:8080/api/bookings/BOOKING_ID/pay \
  -H 'Content-Type: application/json' \
  -d '{"method":"UPI","fail":false}'
```

The booking moves to `CONFIRMED`. Use CARD or WALLET to test other methods on new bookings. Set `fail` to `true` on a pending booking to simulate payment failure.

### Cancel booking

```bash
curl -X POST http://localhost:8080/api/bookings/BOOKING_ID/cancel
```

The booking moves to `CANCELLED`. For a paid booking cancelled before check-in, the full amount is refunded. Search again to verify room availability.

## Key design decisions

- Used separate controller, service and repository layers to keep business logic separate from REST APIs and database access.
- Used H2 and Spring Data JPA to keep the database setup simple.
- Room availability is checked for each night against overlapping pending and confirmed bookings fetched from the database.
- Owner, property and booking IDs are 12-character strings. Existing IDs are checked before saving within the single application instance.
- Booking creation, search, payment and cancellation share a service lock. Booking lookup does not need the lock. Repository writes commit before the lock is released.
- Payment gateway and refund policy are interfaces so their implementations can be replaced without changing booking logic. Mockito simulates the payment gateway.
- Repeated successful payments with the same method and repeated cancellations return the existing booking.

## Assumptions

- Each booking reserves one room of the selected type. Check-out day is not counted as a booked night.
- Room prices are fixed per night in INR.
- Pending bookings hold inventory until payment failure or cancellation. There is no automatic expiry.
- Full refund before check-in, no refund on or after check-in. Cancellation after check-out is not allowed.
- The application runs as a single instance. H2 data is lost on restart.
- Payments and refunds are simulated; no real money is involved.

## With more time

- Add automatic expiry for pending bookings.
- Use a persistent database with transactional locking to support multiple application instances.
- Integrate a real payment gateway with payment retries and persistent idempotency keys.
- Move search filters to database queries and add pagination.
- Add Swagger documentation and more integration and concurrency tests.
