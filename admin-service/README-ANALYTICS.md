# Admin analytics architecture

`admin-service` no longer connects to any application database.

It orchestrates analytics through service-owned internal endpoints:

- `auth-service`: registration/user analytics
- `booking-service`: revenue, bookings, seats, top movies, theater revenue, peak hours and repeat booking analytics
- `movie-service`: show/screen/theater metadata used to calculate occupancy

The admin service forwards the caller's `Authorization: Bearer <access-token>` header to these services. Every internal analytics endpoint is protected with `@PreAuthorize("hasRole('ADMIN')")`.

## Service discovery

Eureka is used through Spring Cloud LoadBalancer. Defaults:

- `http://auth-service`
- `http://booking-service`
- `http://movie-service`

You can override them with:

- `AUTH_SERVICE_URL`
- `BOOKING_SERVICE_URL`
- `MOVIE_SERVICE_URL`

## Important

Do not give `admin-service` the database URLs of auth, booking or movie databases. This keeps the database-per-service boundary intact.

The coordinated backend archive contains the required internal endpoints in the three source services.
