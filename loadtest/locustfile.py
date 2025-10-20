"""
Checks:
- Treat 5xx as failures; known lock-conflict 4xx messages as expected (success).
- After cancel (200) → ride is CANCELLED and driverId empty.
- After accept (200) → ride is ACCEPTED and driverId = accepter.
- After add 50 & deduct 25 (both 200) → balance increases by ~+25.
"""

import time
import random
from urllib.parse import urlencode
from gevent import spawn, joinall
from gevent.lock import Semaphore
from locust import HttpUser, task, between, events


RIDER_CREDENTIALS = [
    {"email": "rider1@example.com", "password": "rider1"},
    {"email": "rider2@example.com", "password": "rider2"},
]

DRIVER_CREDENTIALS = [
    {"email": "driver1@example.com", "password": "driver1"},
    {"email": "driver2@example.com", "password": "driver2"},
]

RIDE_POOL = []
RIDE_POOL_LOCK = Semaphore()
MAX_RIDE_POOL = 200


# Clear state at the beginning of each run to avoid stale IDs across runs
@events.test_start.add_listener
def _on_test_start(environment, **kwargs):
    try:
        with RIDE_POOL_LOCK:
            RIDE_POOL.clear()
    except Exception:
        pass

EXPECTED_CONCURRENCY_TEXT = (
    "Ride status has changed. Please refresh and try again.",
    "Ride is currently being processed by another request. Please try again.",
    "Ride or wallet is currently being processed. Please try again.",
    "Wallet is currently being processed. Please try again.",
    # Additional expected business rejections
    "Ride cannot be accepted",
    # "Ride is outside your availability window",
    "Cannot cancel ride: Ride is already",
    "You already have an active ride. Please complete or cancel it before requesting a new one.",
)


def _mark_result(resp, ok=(200, 201)):
    if not hasattr(resp, "status_code"):
        return
    code = resp.status_code
    body = ""
    try:
        body = resp.text or ""
    except Exception:
        pass
    if code >= 500:
        resp.failure(f"Server error {code}")
    elif code in ok:
        resp.success()
    elif 400 <= code < 500:
        resp.success() if any(m in body for m in EXPECTED_CONCURRENCY_TEXT) else resp.failure(f"Client {code}: {body[:120]}")
    else:
        resp.success()


def _json(resp):
    try:
        return resp.json() if hasattr(resp, "json") else {}
    except Exception:
        return {}


def _norm(status):
    """Normalise status to robustly compare enum name vs display name (e.g., ENROUTE vs "En Route")."""
    s = (status or "").upper()
    return s.replace(" ", "").replace("-", "")


def _request(http, method: str, url: str, *, data=None, headers=None):
    # Use catch_response so we can mark success/failure explicitly
    with http.client.request(method.upper(), url, data=data, headers=headers, catch_response=True) as resp:
        _mark_result(resp)
        return resp


def _login(http, email, password):
    r = _request(http, "post", API_AUTH_LOGIN, data={"email": email, "password": password})
    if r.status_code != 200:
        return None, None
    token = _json(r).get("token")
    headers = {"Authorization": f"Bearer {token}"}
    r2 = _request(http, "get", API_AUTH_USER, headers=headers)
    if r2.status_code != 200:
        return None, None
    return headers, _json(r2).get("data", {}).get("id")


def _register(http, name, email, password, role):
    # Best-effort registration; always mark success so 409s do not count as failures
    try:
        with http.client.request("post", API_AUTH_REGISTER, data={
            "name": name,
            "email": email,
            "password": password,
            "role": role,
        }, catch_response=True) as resp:
            resp.success()
            return resp
    except Exception:
        return None


def _get_ride(http, headers, ride_id):
    return ride_get(http, 'get', {"rideId": ride_id}, headers)


# ---- API helpers to avoid string duplication ----
API_AUTH_LOGIN = "/api/auth/login"
API_AUTH_REGISTER = "/api/auth/register"
API_AUTH_USER = "/api/auth/user"
API_RIDES = "/api/rides"
API_WALLET = "/api/wallet"

def ride_post(http, action: str, data: dict, headers: dict):
    url = f"{API_RIDES}?action={action}"
    return _request(http, "post", url, data=data, headers=headers)

def ride_get(http, action: str, params: dict, headers: dict):
    qs = urlencode({"action": action, **(params or {})})
    url = f"{API_RIDES}?{qs}"
    return _request(http, "get", url, headers=headers)

def wallet_post(http, action: str, data: dict, headers: dict):
    url = f"{API_WALLET}?action={action}"
    return _request(http, "post", url, data=data, headers=headers)

def wallet_get(http, action: str, params: dict, headers: dict):
    qs = urlencode({"action": action, **(params or {})})
    url = f"{API_WALLET}?{qs}"
    return _request(http, "get", url, headers=headers)


class RiderUser(HttpUser):
    wait_time = between(0.2, 0.8)

    def on_start(self):
        creds = random.choice(RIDER_CREDENTIALS)
        # Ensure account exists (best-effort)
        _register(self, name="Rider LoadTest", email=creds["email"], password=creds["password"], role="RIDER")
        self.headers, self.user_id = _login(self, creds["email"], creds["password"])  # type: ignore

    @task(3)
    def request_then_cancel(self):
        if not self.headers or not self.user_id:
            return
        r = ride_post(self, 'request', {"riderId": self.user_id, "pickup": "3000", "destination": "3001"}, self.headers)
        _mark_result(r, ok=(201,))
        if r.status_code != 201:
            return
        body = _json(r)
        data_obj = body.get("data") if isinstance(body, dict) else None
        ride_id = (data_obj or {}).get("id")
        if not ride_id:
            return
        # Publish new ride into a random-access pool so drivers pick randomly
        try:
            with RIDE_POOL_LOCK:
                RIDE_POOL.append(ride_id)
                if len(RIDE_POOL) > MAX_RIDE_POOL:
                    del RIDE_POOL[MAX_RIDE_POOL:]
        except Exception:
            pass
        # Give drivers a short window to attempt accept
        time.sleep(0.05)
        r2 = ride_post(self, 'cancel', {"rideId": ride_id}, self.headers)
        _mark_result(r2)
        if r2.status_code == 200:
            chk = _get_ride(self, self.headers, ride_id)
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                if _norm(data.get("status")) != "CANCELLED" or (data.get("driverId") or "") != "":
                    chk.failure(f"Post-cancel invalid: status={data.get('status')}, driverId={data.get('driverId')}")
        # Cooldown to reduce back-to-back ‘active ride’ rejections
        time.sleep(0.05)

    @task(2)
    def wallet_add_and_deduct(self):
        if not self.headers or not self.user_id:
            return
        # Read balance before
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float((_json(rbal0).get("data") if rbal0.status_code == 200 else 0.0) or 0.0)
        except Exception:
            bal0 = 0.0

        add_amount = "50.00"
        deduct_amount = "25.00"

        g1 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        r1, r2 = joinall([g1, g2])
        _mark_result(r1)
        _mark_result(r2)

        # Verify final balance changed by approximately (add - deduct)
        rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal1)
        try:
            if rbal1.status_code == 200:
                bal1 = float((_json(rbal1).get("data") or bal0))
                expected = round(float(add_amount) - float(deduct_amount), 2)
                delta = round(bal1 - bal0, 2)
                if r1.status_code == 200 and r2.status_code == 200 and abs(delta - expected) > 0.05:
                    rbal1.failure(f"Wallet delta invalid: expected +{expected:.2f}, got {delta:.2f}")
        except Exception:
            pass

    @task(1)
    def wallet_double_add(self):
        if not self.headers or not self.user_id:
            return
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float((_json(rbal0).get("data") if rbal0.status_code == 200 else 0.0) or 0.0)
        except Exception:
            bal0 = 0.0

        add_amount = "20.00"
        g1 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        r1, r2 = joinall([g1, g2])
        _mark_result(r1)
        _mark_result(r2)

        rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal1)
        try:
            if rbal1.status_code == 200:
                bal1 = float((_json(rbal1).get("data") or bal0))
                expected = round(2 * float(add_amount), 2)
                delta = round(bal1 - bal0, 2)
                if r1.status_code == 200 and r2.status_code == 200 and abs(delta - expected) > 0.05:
                    rbal1.failure(f"Wallet delta invalid (double add): expected +{expected:.2f}, got {delta:.2f}")
        except Exception:
            pass

    @task(1)
    def wallet_double_deduct(self):
        if not self.headers or not self.user_id:
            return
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float((_json(rbal0).get("data") if rbal0.status_code == 200 else 0.0) or 0.0)
        except Exception:
            bal0 = 0.0

        deduct_amount = "10.00"
        g1 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        r1, r2 = joinall([g1, g2])
        _mark_result(r1)
        _mark_result(r2)

        rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal1)
        try:
            if rbal1.status_code == 200:
                bal1 = float((_json(rbal1).get("data") or bal0))
                expected = round(-2 * float(deduct_amount), 2)
                delta = round(bal1 - bal0, 2)
                # Only assert when both deductions succeeded (200); otherwise, business rule may reject due to funds
                if r1.status_code == 200 and r2.status_code == 200 and abs(delta - expected) > 0.05:
                    rbal1.failure(f"Wallet delta invalid (double deduct): expected {expected:.2f}, got {delta:.2f}")
        except Exception:
            pass


class DriverUser(HttpUser):
    wait_time = between(0.2, 0.8)

    def on_start(self):
        creds = random.choice(DRIVER_CREDENTIALS)
        # Ensure account exists (best-effort)
        _register(self, name="Driver LoadTest", email=creds["email"], password=creds["password"], role="DRIVER")
        self.headers, self.user_id = _login(self, creds["email"], creds["password"])  # type: ignore

    @task(4)
    def accept_available_ride(self):
        if not self.headers or not self.user_id:
            return
        # Pick a random ride from the pool
        ride_id = None
        try:
            with RIDE_POOL_LOCK:
                if RIDE_POOL:
                    idx = random.randrange(len(RIDE_POOL))
                    ride_id = RIDE_POOL.pop(idx)
        except Exception:
            ride_id = None
        if not ride_id:
            r = ride_get(self, 'available', {"driverId": self.user_id}, self.headers)
            _mark_result(r)
            if r.status_code != 200:
                return
            rides = (_json(r).get("data") or [])
            if not rides:
                return
            ride_id = rides[0].get("id")
            if not ride_id:
                return
        r2 = ride_post(self, 'accept', {"rideId": ride_id, "driverId": self.user_id}, self.headers)
        _mark_result(r2)
        if r2.status_code == 200:
            chk = _get_ride(self, self.headers, ride_id)
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                if _norm(data.get("status")) != "ACCEPTED" or data.get("driverId") != self.user_id:
                    chk.failure(f"Post-accept invalid: status={data.get('status')}, driverId={data.get('driverId')}")
                else:
                    # With some probability, progress the ride to ENROUTE then COMPLETE
                    if random.random() < 0.5:
                        r3 = ride_post(self, 'update-status', {"rideId": ride_id, "status": "ENROUTE"}, self.headers)
                        _mark_result(r3)
                        r4 = ride_post(self, 'complete', {"rideId": ride_id}, self.headers)
                        _mark_result(r4)
                        # Best-effort verification of completed status
                        chk2 = _get_ride(self, self.headers, ride_id)
                        if chk2.status_code == 200:
                            d2 = _json(chk2).get("data") or {}
                            if _norm(d2.get("status")) != "COMPLETED":
                                chk2.failure(f"Post-complete invalid: status={d2.get('status')}")


