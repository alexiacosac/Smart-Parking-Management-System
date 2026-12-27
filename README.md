# Smart Parking Management System

SDT project 3, requirements 7 (microservices), 8 (message queue) and 9 (CI/CD). It implements the
microservices architecture chosen in requirement 6, with the design patterns, class names and API from
requirements 1-5.

## Run the system

You only need [Docker Desktop](https://www.docker.com/products/docker-desktop/), started. In this folder:

```
docker compose up -d --build --wait
```

The first build downloads the dependencies and takes several minutes. Then open:

| What | Address | Login |
|---|---|---|
| Web client and API | http://localhost:8088 | `admin` / `admin123` or `driver` / `driver123` |
| RabbitMQ management | http://localhost:15672 | `parking` / `parking` |

```
docker compose ps                             # status of the containers
docker compose logs -f notification-service   # see the emails / SMS / push messages (simulated)
docker compose down                           # stop, keep the data
docker compose down -v                        # stop and delete the data
```

The gateway listens on 8080 inside Docker, as in the deployment diagram, and is published on 8088 because
8080 is often taken. Copy `.env.example` to `.env` to change the ports, the passwords or the reservation time.

At the first start, four parking locations (one per pricing strategy) and three drivers (one per notification
channel) are created.

## Services

| Service | Port in Docker | Responsibility | Database | Patterns |
|---|---|---|---|---|
| api-gateway | 8080 | Single entry point, routing, authentication, web client | - | |
| parking-service | 8081 | Locations, spaces, pricing, space status, live availability | parking_db | Strategy, State, Observer |
| reservation-service | 8082 | Users, reservations, sessions, expiry scheduler, workflow | reservation_db | Facade, Observer (publisher) |
| payment-service | 8083 | Simulated payments and payment history | payment_db | Factory Method |
| notification-service | 8084 | Consumes events, sends email / SMS / push (simulated) | - | Observer (consumer), Factory Method |

Every service is an independent Spring Boot project with its own `pom.xml`, tests and `Dockerfile`. They share
no code and no tables. Only the gateway and the RabbitMQ page are reachable from outside Docker.

### Synchronous communication: REST (requirement 7)

reservation-service calls the other services when it needs an answer immediately:

| Call | Why |
|---|---|
| `POST parking-service/internal/spaces/{id}/reserve`, `/occupy`, `/release` | change the state of a space |
| `POST parking-service/internal/locations/{id}/cost` | the pricing strategy belongs to the location |
| `POST payment-service/internal/payments` | pay a session |

### Asynchronous communication: RabbitMQ (requirement 8)

| Event (routing key) | Publisher | Consumer |
|---|---|---|
| `reservation.created`, `reservation.expired`, `session.completed` | reservation-service | notification-service, notifies the user |
| `space.status-changed` | parking-service | notification-service, ignores it (not for users) |

The events go to the topic exchange `parking.events` and wait in the durable queue `notification.events`.
A message that fails three times goes to `notification.events.dlq`.

To demonstrate it: run `docker compose stop notification-service`, make a reservation (it still works), look at
the waiting messages in the RabbitMQ page, then run `docker compose start notification-service`. The
notification arrives.

### Where to find each pattern

| Pattern | Code |
|---|---|
| Strategy | `parking-service`, package `pricing`: `PricingStrategy` and its four implementations |
| State | `parking-service`, package `state`: `ParkingSpaceState`; context `domain/ParkingSpace` |
| Observer | package `event` in `parking-service` and `reservation-service`: `ParkingEventPublisher`; `NotificationObserver` in `notification-service` |
| Factory Method | `PaymentProcessorFactory` in `payment-service`, `NotificationChannelFactory` in `notification-service` |
| Facade | `reservation-service`: `facade/ParkingFacade` |

### Consistency

- **Two reservations for one space:** the state object refuses the second one, and `@Version` (optimistic
  locking) covers two requests at exactly the same time. The loser gets `409 Conflict`.
- **Declined payment:** the API answers `402`, the session stays `UNPAID` and the space `OCCUPIED` until a retry
  succeeds. The simulated wallet has 100 RON, so a more expensive session shows this case.
- **Repeated calls:** a space remembers which reservation or session holds it, and a session is charged at most
  once, so a request can safely be repeated after a timeout.

## API

All addresses start with `http://localhost:8088`. Authentication is HTTP Basic.

| Method and path | Who | |
|---|---|---|
| `GET /api/locations`, `/{id}`, `/{id}/spaces?status=` | everyone | locations and spaces |
| `GET /api/locations/{id}/availability` | everyone | counters and status of each space |
| `GET /api/locations/{id}/availability/stream` | everyone | the same in real time (Server-Sent Events) |
| `POST /api/locations`, `PUT` / `DELETE /{id}` | admin | manage locations |
| `PUT /api/locations/{id}/pricing` | admin | change the pricing rule |
| `POST /api/locations/{id}/spaces`, `PUT` / `DELETE /{spaceId}` | admin | manage spaces |
| `POST .../spaces/{spaceId}/out-of-service`, `/return-to-service` | admin | availability of a space |
| `GET` / `POST /api/users`, `GET` / `PUT /{id}` | driver, admin | users and their notification channel |
| `GET` / `POST /api/reservations`, `POST /{id}/cancel` | driver, admin | reservations |
| `GET` / `POST /api/sessions`, `POST /{id}/end` | driver, admin | enter; leave and pay |
| `GET /api/payments?sessionId=` | driver, admin | payment history |
| `GET /api/notifications?userId=` | driver, admin | the most recent notifications |

Pricing rules:

```json
{"type": "HOURLY", "hourlyRate": 5, "freeMinutes": 15}
{"type": "FLAT_RATE", "flatFee": 20}
{"type": "PEAK_OFF_PEAK", "peakRate": 10, "offPeakRate": 4, "peakStart": "08:00", "peakEnd": "18:00"}
{"type": "DAILY_CAP", "hourlyRate": 8, "dailyCap": 60}
```

## Postman

Import `postman/smart-parking.postman_collection.json` and run the whole collection in order. It creates its own
location and deletes it at the end, so it can be run again.

A reservation expires after 15 minutes, so the expiry checks are skipped by default. To include them, start the
system with a short time (PowerShell):

```powershell
$env:RESERVATION_HOLD='15s'; $env:RESERVATION_EXPIRY_CHECK='2s'; docker compose up -d --wait
```

To go back to 15 minutes, run `docker compose up -d --wait` in a new terminal.

## CI/CD (requirement 9)

`.github/workflows/ci-cd.yml` runs on every push to `main` and on every pull request:

1. **build-and-test** builds each service and runs its tests (`mvn verify`), in parallel.
2. **deploy-and-test** builds the Docker images, starts the whole system with Docker Compose and runs the Postman
   collection against it.
3. **deploy-local** (optional) deploys to your own Docker. Register a self-hosted runner on the computer
   (GitHub: Settings > Actions > Runners) and set the repository variable `DEPLOY_LOCAL` to `true`. Use it only
   in a private repository, because a runner executes the code of the repository on your computer.

To start using it, push this folder to a GitHub repository with the branch `main`.

The same stages run on your computer, without GitHub, with
`powershell -ExecutionPolicy Bypass -File scripts/pipeline.ps1`. This also needs Maven, Java 17 or newer and Node.js.

## Limits of this proof of concept

- There are two accounts, one per role. The `driver` account can act for every user; the user is chosen with
  `userId`, as in the sequence diagrams.
- notification-service has no database, so its list of sent notifications is lost at a restart.
- If RabbitMQ is down, reservations still work, but the events of that period are lost.
- Communication is over HTTP. HTTPS would be added in front of the gateway in production.

## Additions to the design from part 1

- `/api/users` and `/api/notifications`, because the diagram had no way to register a user or to see what was sent.
- The gateway authentication has concrete rules: the availability is public, management is only for `admin`.
- The events contain the contact data of the user, because notification-service has no database to look it up.
- Sessions have a status `UNPAID`, for the declined payment described in requirement 6.2.
