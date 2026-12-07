# CampusHub Page Contract (Spring MVC + Thymeleaf)

Reference of every route, access rule, model attribute, and POST form field.
Every POST form uses Spring Security CSRF protection (`th:action` adds `_csrf` automatically).

## Global Model Attributes (`CurrentUserAdvice`)
| Name | Type | Meaning |
|---|---|---|
| `currentUser` | `User` or `null` | Signed-in user (`id, fullName, email, studentIdNumber, phone, role`) |
| `isAdmin` | `boolean` | `true` for `ADMIN` accounts |
| `unreadNotifications` | `long` | Unread notification count (`0` when logged out) |

Common flash attributes after redirects: `successMessage`, `errorMessage`, `fieldErrors`, `justBooked`, `paymentSuccess`, `awaitingCash`, `cancelSuccess`, `registerSuccess`.

## Public Routes
| URL | Method | Model Attributes | Form / Query Params |
|---|---|---|---|
| `/` | `GET` | `featuredEvents`, `categories`, `totalEvents`, `totalAvailableTickets` | |
| `/events` | `GET` | `events`, `categories`, `query`, `selectedCategory` | query: `q`, `category` |
| `/events/{id}` | `GET` | `event`, `bookingForm`, `maxPerBooking`, `maxBookable` | |
| `/login` | `GET` / `POST` | | `email`, `password` (POST `/login`). Redirects admins to `/admin/dashboard`, students to `/dashboard`. |
| `/register` | `GET` / `POST` | `registerForm` | `fullName`, `email`, `studentIdNumber`, `password`, `confirmPassword`, `phone` (optional) |
| `/logout` | `POST` | | Redirects to `/?loggedOut` |
| `/access-denied` | `GET` | | Renders `error/access-denied` |

## Authenticated Student Routes
| URL | Method | Model Attributes | Form / Query Params |
|---|---|---|---|
| `/dashboard` | `GET` | `student`, `firstName`, `bookings`, `upcomingBookings`, `payments`, `ticketsBooked`, `totalSpent`, `cancelledBookings`, `events`, `categories`, `query`, `selectedCategory`, `selectedPrice`, `selectedSort` | query: `q`, `category`, `price` (`all`/`free`/`paid`), `sort` (`date`/`price`/`seats`/`newest`) |
| `/checkout/{eventId}` | `GET` | `event`, `quantity`, `maxBookable`, `unitPrice`, `orderTotal`, `paymentForm` | query: `qty` |
| `/checkout/{eventId}` | `POST` | on error: same as GET + `errorMessage`, `fieldErrors` | `ticketQuantity`, `paymentMethod` (`card` \| `cash`), `cardholderName`, `cardNumber`, `expiry`, `cvv` |
| `/bookings` | `GET` | `bookings`, `payments` | |
| `/bookings/confirmation/{reference}` | `GET` | `booking`, `event`, `payment`, `tickets` | |
| `/bookings/{reference}/cancel` | `POST` | | none (refused within 24h of event start) |
| `/tickets` | `GET` | `tickets` | |
| `/tickets/{code}` | `GET` | `ticket` | |
| `/tickets/{code}/qr.png` | `GET` | PNG image (`280x280`) | |
| `/notifications` | `GET` | `notifications` | |
| `/notifications/{id}/read` | `POST` | | none |
| `/notifications/read-all` | `POST` | | none |

## Admin Routes (`ROLE_ADMIN` required)
All admin pages also receive `activeNav`, `pageTitle`, `pageSubtitle`.

| URL | Method | Model Attributes | Form / Query Params |
|---|---|---|---|
| `/admin`, `/admin/` | `GET` | redirects to `/admin/dashboard` | |
| `/admin/dashboard` | `GET` | `dashboard` (`AdminDashboard` record) | |
| `/admin/events` | `GET` | `events`, `stats`, `query` | query: `q` |
| `/admin/events/new`, `/admin/events/{id}/edit` | `GET` | `eventForm`, `editMode`, `eventId`, `categories`, `venues`, `ticketsSold` | |
| `/admin/events`, `/admin/events/{id}` | `POST` | on error: `eventForm`, `errorMessage`, `fieldErrors` | `title`, `category`, `venue`, `description`, `eventDate`, `eventTime`, `endTime`, `registrationDeadline`, `ticketPrice`, `totalTickets`, `eventStatus` (`draft`/`published`), `eventImage` |
| `/admin/events/{id}/delete` | `POST` | | none (only when event has 0 bookings) |
| `/admin/bookings` | `GET` | `bookings`, `payments`, `events`, `query`, `selectedStatus`, `selectedEventId` | query: `q`, `status`, `eventId` |
| `/admin/bookings/{reference}/confirm-cash` | `POST` | | none |
| `/admin/users` | `GET` | `accounts`, `query` | query: `q` |
| `/admin/users` | `POST` | flash `createErrors`, `createForm` on error | `fullName`, `email`, `password`, `confirmPassword`, `role` (`admin`/`student`), `studentIdNumber`, `phone` |
| `/admin/payments` | `GET` | `payments` (latest 200) | |
| `/admin/reports` | `GET` | `kpis`, `revenueByEvent`, `revenueByCategory`, `revenueByMonth` | |
| `/admin/check-in` | `GET` / `POST` | | `ticketCode` |

## Business Rules (Enforced in MySQL)
- **Seat locking**: `sp_create_booking` locks the event row with `FOR UPDATE`, creates a `PENDING` booking, and decrements `available_capacity`. Free events are confirmed immediately.
- **Card payment**: `sp_process_payment` approves valid Luhn cards except `4000 0000 0000 0002` (declined -> booking expires and seats are released).
- **Cash payment**: `sp_request_cash_payment` holds seats for 6 hours (360 minutes) until an admin confirms via `sp_confirm_cash_payment`.
- **Stale cleanup**: `sp_expire_stale_bookings` expires unpaid card bookings after 15 minutes and unpaid cash bookings after 6 hours.
