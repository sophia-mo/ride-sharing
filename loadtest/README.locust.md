# Locust Concurrency Test – How it inspects the locks

## Purpose
Verify the pessimistic locking prevents two race conditions.

## Targets
- Cancel vs Accept: rider cancels while drivers try to accept the same ride
- Wallet add vs deduct: rider top‑up while deduction happens

## How the script creates races
- Logs in as seeded users (rider1/2, driver1/2) to get a JWT
- RiderUser
  - request_then_cancel: POST request ride → publish rideId to a shared pool → short sleep (~50ms) → POST cancel
    - Drivers randomly pick from the pool and attempt accept, creating real cancel/accept races
  - wallet_add_and_deduct: concurrently POST add‑funds and POST deduct‑funds for the SAME rider (gevent)
    - Two operations overlap on that user’s wallet, exercising wallet locks
- DriverUser
  - accept_available_ride: pick a random rideId from the shared pool (if any) → POST accept; otherwise GET available → POST accept
    - Multiple drivers contend on recent rides; only one should succeed per ride

## How to run (brief)
```
cd loadtest
locust --host=http://localhost:8080
```
Open http://localhost:8089, set Users (e.g., 20–40) and Spawn rate (e.g., 5–10), then start.

## What “good” looks like
- Some 4xx errors with messages like:
  - “status has changed. Please refresh and try again.”
  - “Ride is currently being processed …” / “Wallet is currently being processed …”
  These indicate contention was detected and safely blocked.
- Exactly one accept per ride; others fail gracefully.
- Low/no 5xx errors during race windows.

## Out‑of‑expectation failures (when the test will fail)
- Cancelled ride is later observed as ACCEPTED (post‑cancel status check fails)
- Accept returns 200 but ride status/driver assignment does not match the accepter (post‑accept check fails)
- Wallet balance mismatch: when both add‑funds(50) and deduct‑funds(25) return 200, the final balance does not increase by ~+25.00 (flags “Wallet delta invalid …”)
- Any 5xx response from API endpoints
- Repeated unexpected 4xx (messages not in the allow‑list), e.g., validation errors not caused by contention

## Tuning levers
- Increase Users/Spawn rate in the UI for more contention
- Adjust `@task(n)` weights to bias certain scenarios
- Lower `wait_time` ranges to tighten overlap

## Extra checks implemented in the script
- Automatic marking of 5xx as failures
- Known lock-conflict messages on 4xx marked as success (expected contention)
- Wallet balance delta check (+25.00 after add 50 then deduct 25); flags failure if both ops reported success but balance did not change accordingly

## Expected 4xx allow‑list (treated as success)
- Ride status has changed. Please refresh and try again.: another thread changed the ride first; optimistic/concurrent change detected
- Ride is currently being processed by another request. Please try again.: lock contention on ride; request safely rejected
- Ride or wallet is currently being processed. Please try again.: combined lock contention detected; request safely rejected
- Wallet is currently being processed. Please try again.: wallet lock contention; request safely rejected
- Ride cannot be accepted: ride state no longer allows acceptance (e.g., CANCELLED or not REQUESTED)
- Ride is outside your availability window: business rule blocks accept based on driver availability
- Cannot cancel ride: Ride is already …: rider attempted to cancel after the ride moved to a non‑cancellable state
- You already have an active ride. Please complete or cancel it before requesting a new one.: business rule prevents multiple active rides

Tip: If you want these to count as failures for diagnostic runs, remove individual lines from the allow‑list in `EXPECTED_CONCURRENCY_TEXT` in `locustfile.py` and re‑run.

## Steps to perform a load test
1. Start the system
   - Backend running at `http://localhost:8080` (e.g., `./start-dev.sh`)
2. Install test dependencies (once)
   - `pip install -r loadtest/requirements.txt` (or `pip install locust`)
3. Launch Locust
   - `cd loadtest`
   - `locust --host=http://localhost:8080`
4. In the web UI (`http://localhost:8089`), enter:
   - Number of users: 20
   - Ramp up (users per second): 10
   - Run time (Advanced): 3m
   - Start
5. Observe during the run
   - Statistics: 5xx should be ~0; response times stable
   - Failures: should be empty unless there is a real fault
   - Post‑condition failures will appear as messages (e.g., “Wallet delta invalid …”, “Post‑accept invalid …”, “Post‑cancel invalid …”) and must be investigated
6. Export evidence (optional)
   - Use “Download Data” → requests.csv / failures.csv; HTML report is saved under `loadtest/.local/`