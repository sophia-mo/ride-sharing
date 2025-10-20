"""
Locust Load Test for Gang-of-Four Ride-Sharing Application
Tests concurrency control for ride cancellation vs acceptance and wallet operations.
"""

import random
from urllib.parse import urlencode
from gevent import spawn, joinall, sleep
from gevent.lock import Semaphore
from locust import HttpUser, task, between, events


RIDER_CREDENTIALS = [
    {"email": "rider1@example.com", "password": "rider1", "name": "Rider One"},
    {"email": "rider2@example.com", "password": "rider2", "name": "Rider Two"},
    {"email": "rider3@example.com", "password": "rider3", "name": "Rider Three"},
    {"email": "rider4@example.com", "password": "rider4", "name": "Rider Four"},
]

DRIVER_CREDENTIALS = [
    {"email": "driver1@example.com", "password": "driver1", "name": "Driver One"},
    {"email": "driver2@example.com", "password": "driver2", "name": "Driver Two"},
    {"email": "driver3@example.com", "password": "driver3", "name": "Driver Three"},
    {"email": "driver4@example.com", "password": "driver4", "name": "Driver Four"},
]

RIDE_POOL = []
RIDE_POOL_LOCK = Semaphore()
MAX_RIDE_POOL = 200

EXPECTED_CONCURRENCY_TEXT = (
    "Ride status has changed. Please refresh and try again.",
    "Ride is currently being processed by another request. Please try again.",
    "Ride or wallet is currently being processed. Please try again.",
    "Wallet is currently being processed. Please try again.",
    "Ride cannot be accepted",
    "Cannot cancel ride: Ride is already",
    "You already have an active ride. Please complete or cancel it before requesting a new one.",
    "Ride is outside your availability window",
    "User with this email already exists"
)

API_AUTH_LOGIN = "/api/auth/login"
API_AUTH_REGISTER = "/api/auth/register"
API_AUTH_USER = "/api/auth/user"
API_RIDES = "/api/rides"
API_WALLET = "/api/wallet"


@events.test_start.add_listener
def on_test_start(environment, **kwargs):
    try:
        with RIDE_POOL_LOCK:
            RIDE_POOL.clear()
    except Exception:
        pass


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
        resp.failure(f"Server error {code}: {body[:200]}")
    elif code in ok:
        resp.success()
    elif 400 <= code < 500:
        resp.success() if any(m in body for m in EXPECTED_CONCURRENCY_TEXT) else resp.failure(f"Client error {code}: {body[:200]}")
    else:
        resp.success()


def _request(http, method: str, url: str, *, data=None, headers=None, name=None):
    with http.client.request(method.upper(), url, data=data, headers=headers, catch_response=True, name=name) as resp:
        _mark_result(resp)
        return resp


def _json(resp):
    try:
        return resp.json() if hasattr(resp, "json") else {}
    except Exception:
        return {}


def _norm(status):
    s = (status or "").upper()
    return s.replace(" ", "").replace("-", "")


def ride_post(http, action: str, data: dict, headers: dict):
    return _request(http, "post", f"{API_RIDES}?action={action}", data=data, headers=headers)


def ride_get(http, action: str, params: dict, headers: dict):
    url = f"{API_RIDES}?{urlencode({'action': action, **(params or {})})}"
    return _request(http, "get", url, headers=headers)


def wallet_post(http, action: str, data: dict, headers: dict):
    return _request(http, "post", f"{API_WALLET}?action={action}", data=data, headers=headers)


def wallet_get(http, action: str, params: dict, headers: dict):
    url = f"{API_WALLET}?{urlencode({'action': action, **(params or {})})}"
    return _request(http, "get", url, headers=headers)


def _register_user(http, name, email, password, role):
    try:
        with http.client.request("post", API_AUTH_REGISTER, data={"name": name, "email": email, "password": password, "role": role}, catch_response=True, name="auth_register") as resp:
            if resp.status_code in (200, 201, 409):
                resp.success()
                return True
            elif resp.status_code >= 500:
                resp.failure(f"Server error during registration: {resp.status_code}")
                print(f"BACKEND ERROR: Registration failed with {resp.status_code} for {email}")
                return False
            else:
                resp.failure(f"Registration failed: {resp.status_code}")
                return False
    except Exception as e:
        print(f"Registration exception: {e}")
        return False


def _login_user(http, email, password):
    try:
        r = _request(http, "post", API_AUTH_LOGIN, data={"email": email, "password": password})
        if r.status_code != 200:
            return None, None
        token = _json(r).get("token")
        if not token:
            return None, None
        headers = {"Authorization": f"Bearer {token}"}
        r2 = _request(http, "get", API_AUTH_USER, headers=headers)
        if r2.status_code != 200:
            return None, None
        user_id = _json(r2).get("data", {}).get("id")
        return headers, user_id
    except Exception as e:
        print(f"Login exception: {e}")
        return None, None


def _verify_wallet_exists(http, user_id, headers):
    try:
        with http.client.request("get", f"{API_WALLET}?action=balance&userId={user_id}", headers=headers, catch_response=True) as r:
            _mark_result(r)
            return r.status_code == 200
    except Exception:
        return False


def _ensure_user_ready(http, creds, role):
    email, password, name = creds["email"], creds["password"], creds["name"]
    if not _register_user(http, name, email, password, role):
        return None, None
    headers, user_id = _login_user(http, email, password)
    if not headers or not user_id:
        return None, None
    for attempt in range(5):
        if _verify_wallet_exists(http, user_id, headers):
            return headers, user_id
        if attempt < 4:
            sleep(0.2 * (attempt + 1))
    return None, None


def _get_ride_details(http, headers, ride_id):
    return ride_get(http, 'get', {"rideId": ride_id}, headers)


def _add_ride_to_pool(ride_id):
    try:
        with RIDE_POOL_LOCK:
            RIDE_POOL.append(ride_id)
            if len(RIDE_POOL) > MAX_RIDE_POOL:
                del RIDE_POOL[:len(RIDE_POOL) - MAX_RIDE_POOL]
    except Exception as e:
        print(f"Error adding ride to pool: {e}")


def _get_random_ride_from_pool():
    try:
        with RIDE_POOL_LOCK:
            if RIDE_POOL:
                return RIDE_POOL.pop(random.randrange(len(RIDE_POOL)))
    except Exception as e:
        print(f"Error getting ride from pool: {e}")
    return None


class RiderUser(HttpUser):
    wait_time = between(0.2, 0.8)
    
    def on_start(self):
        creds = random.choice(RIDER_CREDENTIALS)
        self.headers, self.user_id = _ensure_user_ready(self, creds, "RIDER")
    
    @task(3)
    def request_then_cancel(self):
        if not self.headers or not self.user_id:
            return
        r = ride_post(self, 'request', {"riderId": self.user_id, "pickup": "3000", "destination": "3001"}, self.headers)
        _mark_result(r, ok=(201,))
        if r.status_code != 201:
            return
        ride_id = (_json(r).get("data") or {}).get("id")
        if not ride_id:
            return
        _add_ride_to_pool(ride_id)
        sleep(0.05)
        r2 = ride_post(self, 'cancel', {"rideId": ride_id}, self.headers)
        _mark_result(r2)
        if r2.status_code == 200:
            chk = _get_ride_details(self, self.headers, ride_id)
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                if _norm(data.get("status")) != "CANCELLED" or (data.get("driverId") or "") != "":
                    chk.failure(f"Post-cancel invalid: status={data.get('status')}, driverId={data.get('driverId')}")
        sleep(0.05)
    
    @task(2)
    def wallet_add_and_deduct(self):
        if not self.headers or not self.user_id:
            return
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        add_amount, deduct_amount = "50.00", "25.00"
        g1 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        _mark_result(r1)
        _mark_result(r2)
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(float(add_amount) - float(deduct_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(f"Wallet balance inconsistent: expected delta={expected_delta:.2f}, actual delta={actual_delta:.2f}")
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")
    
    @task(1)
    def wallet_double_add(self):
        if not self.headers or not self.user_id:
            return
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        add_amount = "20.00"
        g1 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'add-funds', {"userId": self.user_id, "amount": add_amount}, self.headers))
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        _mark_result(r1)
        _mark_result(r2)
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(2 * float(add_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(f"Wallet balance inconsistent (double add): expected delta={expected_delta:.2f}, actual delta={actual_delta:.2f}")
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")
    
    @task(1)
    def wallet_double_deduct(self):
        if not self.headers or not self.user_id:
            return
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        deduct_amount = "10.00"
        g1 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        g2 = spawn(lambda: wallet_post(self, 'deduct-funds', {"userId": self.user_id, "amount": deduct_amount}, self.headers))
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        _mark_result(r1)
        _mark_result(r2)
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(-2 * float(deduct_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(f"Wallet balance inconsistent (double deduct): expected delta={expected_delta:.2f}, actual delta={actual_delta:.2f}")
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")


class DriverUser(HttpUser):
    wait_time = between(0.2, 0.8)
    
    def on_start(self):
        creds = random.choice(DRIVER_CREDENTIALS)
        self.headers, self.user_id = _ensure_user_ready(self, creds, "DRIVER")
    
    @task(4)
    def accept_available_ride(self):
        if not self.headers or not self.user_id:
            return
        ride_id = _get_random_ride_from_pool()
        if not ride_id:
            r = ride_get(self, 'available', {"driverId": self.user_id}, self.headers)
            _mark_result(r)
            if r.status_code != 200:
                return
            rides = _json(r).get("data") or []
            if not rides:
                return
            ride_id = rides[0].get("id")
            if not ride_id:
                return
        r2 = ride_post(self, 'accept', {"rideId": ride_id, "driverId": self.user_id}, self.headers)
        _mark_result(r2)
        if r2.status_code == 200:
            chk = _get_ride_details(self, self.headers, ride_id)
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                if _norm(data.get("status")) != "ACCEPTED" or data.get("driverId") != self.user_id:
                    chk.failure(f"Post-accept invalid: status={data.get('status')}, driverId={data.get('driverId')} (expected {self.user_id})")
                else:
                    if random.random() < 0.5:
                        r3 = ride_post(self, 'update-status', {"rideId": ride_id, "status": "ENROUTE"}, self.headers)
                        _mark_result(r3)
                        if r3.status_code == 200:
                            r4 = ride_post(self, 'complete', {"rideId": ride_id}, self.headers)
                            _mark_result(r4)
                            if r4.status_code == 200:
                                chk2 = _get_ride_details(self, self.headers, ride_id)
                                if chk2.status_code == 200:
                                    d2 = _json(chk2).get("data") or {}
                                    if _norm(d2.get("status")) != "COMPLETED":
                                        chk2.failure(f"Post-complete invalid: status={d2.get('status')} (expected COMPLETED)")
