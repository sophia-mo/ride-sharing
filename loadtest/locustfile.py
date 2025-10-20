"""
Locust Load Test for Gang-of-Four Ride-Sharing Application

Purpose:
- Verify pessimistic locking prevents race conditions in concurrent scenarios
- Test Cancel vs Accept: rider cancels while drivers try to accept the same ride
- Test Wallet operations: concurrent add/deduct operations on the same wallet

Checks:
- Treat 5xx as failures; known lock-conflict 4xx messages as expected (success)
- After cancel (200) → ride is CANCELLED and driverId empty
- After accept (200) → ride is ACCEPTED and driverId = accepter
- After add 50 & deduct 25 (both 200) → balance increases by ~+25
"""

import time
import random
from urllib.parse import urlencode
from gevent import spawn, joinall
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

# Shared ride pool for concurrent access testing
RIDE_POOL = []
RIDE_POOL_LOCK = Semaphore()
MAX_RIDE_POOL = 200

# Expected concurrency-related messages (these are successes, not failures)
EXPECTED_CONCURRENCY_TEXT = (
    "Ride status has changed. Please refresh and try again.",
    "Ride is currently being processed by another request. Please try again.",
    "Ride or wallet is currently being processed. Please try again.",
    "Wallet is currently being processed. Please try again.",
    # Additional expected business rejections
    "Ride cannot be accepted",
    "Cannot cancel ride: Ride is already",
    "You already have an active ride. Please complete or cancel it before requesting a new one.",
)


@events.test_start.add_listener
def on_test_start(environment, **kwargs):
    """Clear ride pool at the beginning of each test run"""
    try:
        with RIDE_POOL_LOCK:
            RIDE_POOL.clear()
    except Exception:
        pass


API_AUTH_LOGIN = "/api/auth/login"
API_AUTH_REGISTER = "/api/auth/register"
API_AUTH_USER = "/api/auth/user"
API_RIDES = "/api/rides"
API_WALLET = "/api/wallet"


def _mark_result(resp, ok=(200, 201)):
    """
    Mark response as success or failure based on status code and content.
    
    Args:
        resp: Response object with catch_response=True
        ok: Tuple of expected success status codes
    """
    if not hasattr(resp, "status_code"):
        return
    
    code = resp.status_code
    body = ""
    try:
        body = resp.text or ""
    except Exception:
        pass
    
    # Server errors are always failures
    if code >= 500:
        resp.failure(f"Server error {code}: {body[:200]}")
    # Expected success codes
    elif code in ok:
        resp.success()
    # Client errors - check if expected concurrency message
    elif 400 <= code < 500:
        if any(msg in body for msg in EXPECTED_CONCURRENCY_TEXT):
            resp.success()  # Expected concurrency-related rejection
        else:
            resp.failure(f"Client error {code}: {body[:200]}")
    else:
        resp.success()


def _request(http, method: str, url: str, *, data=None, headers=None, name=None):
    """
    Make an HTTP request with automatic success/failure marking.
    
    Args:
        http: HttpUser instance
        method: HTTP method (get, post, etc.)
        url: URL path
        data: Request body data (for POST)
        headers: Request headers
        name: Optional name for grouping in Locust stats
    
    Returns:
        Response object
    """
    with http.client.request(
        method.upper(), 
        url, 
        data=data, 
        headers=headers, 
        catch_response=True,
        name=name
    ) as resp:
        _mark_result(resp)
        return resp


def _json(resp):
    """Safely extract JSON from response"""
    try:
        return resp.json() if hasattr(resp, "json") else {}
    except Exception:
        return {}


def _norm(status):
    """Normalise status string for robust comparison (e.g., ENROUTE vs "En Route")"""
    s = (status or "").upper()
    return s.replace(" ", "").replace("-", "")


def ride_post(http, action: str, data: dict, headers: dict):
    """POST request to rides endpoint"""
    url = f"{API_RIDES}?action={action}"
    return _request(http, "post", url, data=data, headers=headers)


def ride_get(http, action: str, params: dict, headers: dict):
    """GET request to rides endpoint"""
    qs = urlencode({"action": action, **(params or {})})
    url = f"{API_RIDES}?{qs}"
    return _request(http, "get", url, headers=headers)


def wallet_post(http, action: str, data: dict, headers: dict):
    """POST request to wallet endpoint"""
    url = f"{API_WALLET}?action={action}"
    return _request(http, "post", url, data=data, headers=headers)


def wallet_get(http, action: str, params: dict, headers: dict):
    """GET request to wallet endpoint"""
    qs = urlencode({"action": action, **(params or {})})
    url = f"{API_WALLET}?{qs}"
    return _request(http, "get", url, headers=headers)


def _register_user(http, name, email, password, role):
    """
    Attempt to register a user. Returns True if successful or user already exists.
    """
    try:
        with http.client.request(
            "post", 
            API_AUTH_REGISTER, 
            data={
                "name": name,
                "email": email,
                "password": password,
                "role": role,
            }, 
            catch_response=True
        ) as resp:
            # 200/201 = success, 409 = already exists (also OK)
            if resp.status_code in (200, 201, 409):
                resp.success()
                return True
            elif resp.status_code >= 500:
                # Server error during registration - this is a backend bug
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
    """
    Login and return (headers, user_id) tuple.
    Returns (None, None) on failure.
    """
    try:
        # Login request
        r = _request(http, "post", API_AUTH_LOGIN, data={"email": email, "password": password})
        if r.status_code != 200:
            return None, None
        
        # Extract token
        token = _json(r).get("token")
        if not token:
            return None, None
        
        headers = {"Authorization": f"Bearer {token}"}
        
        # Get user details
        r2 = _request(http, "get", API_AUTH_USER, headers=headers)
        if r2.status_code != 200:
            return None, None
        
        user_data = _json(r2).get("data", {})
        user_id = user_data.get("id")
        
        return headers, user_id
        
    except Exception as e:
        print(f"Login exception: {e}")
        return None, None


def _verify_wallet_exists(http, user_id, headers):
    """
    Verify that user has a wallet by attempting to get balance.
    Returns True if wallet exists, False otherwise.
    """
    try:
        with http.client.request(
            "get",
            f"{API_WALLET}?action=balance&userId={user_id}",
            headers=headers,
            catch_response=True
        ) as r:
            # Don't mark as failure - we're just checking
            r.success()
            # 200 = wallet exists, 404 = no wallet
            return r.status_code == 200
    except Exception:
        return False


def _ensure_user_ready(http, creds, role):
    """
    Ensure user is fully set up (registered, logged in, has wallet).
    
    Args:
        http: HttpUser instance
        creds: Dictionary with 'email', 'password', 'name'
        role: User role ('RIDER' or 'DRIVER')
    
    Returns:
        (headers, user_id) tuple on success, (None, None) on failure
    """
    email = creds["email"]
    password = creds["password"]
    name = creds["name"]
    
    # Step 1: Register (or verify already exists)
    registered = _register_user(http, name, email, password, role)
    if not registered:
        return None, None
    
    # Step 2: Login
    headers, user_id = _login_user(http, email, password)
    if not headers or not user_id:
        return None, None
    
    # Step 3: Verify wallet exists
    # Try multiple times with progressive backoff, in case wallet creation is async
    max_attempts = 5
    for attempt in range(max_attempts):
        if _verify_wallet_exists(http, user_id, headers):
            return headers, user_id
        
        if attempt < max_attempts - 1:  # Don't sleep after last attempt
            delay = 0.2 * (attempt + 1)  # Progressive backoff: 0.2s, 0.4s, 0.6s, 0.8s
            time.sleep(delay)
    
    # Wallet not found - return None to skip this user
    return None, None


def _get_ride_details(http, headers, ride_id):
    """Get ride details by ID"""
    return ride_get(http, 'get', {"rideId": ride_id}, headers)


def _add_ride_to_pool(ride_id):
    """Thread-safe addition of ride to shared pool"""
    try:
        with RIDE_POOL_LOCK:
            RIDE_POOL.append(ride_id)
            if len(RIDE_POOL) > MAX_RIDE_POOL:
                # Keep pool size manageable by removing oldest rides
                del RIDE_POOL[:len(RIDE_POOL) - MAX_RIDE_POOL]
    except Exception as e:
        print(f"Error adding ride to pool: {e}")


def _get_random_ride_from_pool():
    """Thread-safe retrieval of random ride from pool"""
    try:
        with RIDE_POOL_LOCK:
            if RIDE_POOL:
                idx = random.randrange(len(RIDE_POOL))
                return RIDE_POOL.pop(idx)
    except Exception as e:
        print(f"Error getting ride from pool: {e}")
    return None


class RiderUser(HttpUser):
    """
    Simulates rider behavior:
    - Request rides then cancel (to create race conditions with drivers)
    - Concurrent wallet operations (add/deduct funds)
    """
    
    wait_time = between(0.2, 0.8)
    
    def on_start(self):
        """Initialize rider user session"""
        creds = random.choice(RIDER_CREDENTIALS)
        self.headers, self.user_id = _ensure_user_ready(self, creds, "RIDER")
        # If initialization fails, tasks will bail out early due to None checks
    
    @task(3)
    def request_then_cancel(self):
        """
        Test ride request and cancellation flow.
        Creates race condition: rider cancels while drivers try to accept.
        
        Expected outcomes:
        - Either cancel succeeds (ride is CANCELLED, no driver)
        - Or driver accepts first (cancel fails with expected error)
        """
        if not self.headers or not self.user_id:
            return
        
        # Request a ride
        r = ride_post(
            self, 
            'request', 
            {
                "riderId": self.user_id, 
                "pickup": "3000", 
                "destination": "3001"
            }, 
            self.headers
        )
        _mark_result(r, ok=(201,))
        
        if r.status_code != 201:
            return
        
        # Extract ride ID
        body = _json(r)
        data_obj = body.get("data") if isinstance(body, dict) else None
        ride_id = (data_obj or {}).get("id")
        
        if not ride_id:
            return
        
        # Publish ride to pool so drivers can race to accept it
        _add_ride_to_pool(ride_id)
        
        # Brief delay to allow drivers to attempt acceptance
        time.sleep(0.05)
        
        # Attempt to cancel (may fail if driver already accepted)
        r2 = ride_post(self, 'cancel', {"rideId": ride_id}, self.headers)
        _mark_result(r2)
        
        # Verify post-cancel state if cancel succeeded
        if r2.status_code == 200:
            chk = _get_ride_details(self, self.headers, ride_id)
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                status = _norm(data.get("status"))
                driver_id = data.get("driverId") or ""
                
                # After successful cancel, ride must be CANCELLED with no driver
                if status != "CANCELLED" or driver_id != "":
                    chk.failure(
                        f"Post-cancel state invalid: status={data.get('status')}, "
                        f"driverId={driver_id}"
                    )
        
        # Brief cooldown to prevent "already have active ride" errors
        time.sleep(0.05)
    
    @task(2)
    def wallet_add_and_deduct(self):
        """
        Test concurrent wallet operations (add + deduct).
        Creates race condition: two operations on same wallet at same time.
        
        Expected outcome:
        - If both succeed: balance increases by (add_amount - deduct_amount)
        - If one fails: that's OK due to concurrency control
        """
        if not self.headers or not self.user_id:
            return
        
        # Get initial balance
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        
        add_amount = "50.00"
        deduct_amount = "25.00"
        
        # Spawn concurrent operations
        g1 = spawn(lambda: wallet_post(
            self, 'add-funds', 
            {"userId": self.user_id, "amount": add_amount}, 
            self.headers
        ))
        g2 = spawn(lambda: wallet_post(
            self, 'deduct-funds', 
            {"userId": self.user_id, "amount": deduct_amount}, 
            self.headers
        ))
        
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        
        _mark_result(r1)
        _mark_result(r2)
        
        # Verify final balance if both operations succeeded
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(float(add_amount) - float(deduct_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    
                    # Allow small floating-point tolerance
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(
                            f"Wallet balance inconsistent: expected delta={expected_delta:.2f}, "
                            f"actual delta={actual_delta:.2f}"
                        )
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")
    
    @task(1)
    def wallet_double_add(self):
        """
        Test concurrent add operations.
        Creates race condition: two add operations on same wallet simultaneously.
        
        Expected outcome:
        - If both succeed: balance increases by (2 × amount)
        """
        if not self.headers or not self.user_id:
            return
        
        # Get initial balance
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        
        add_amount = "20.00"
        
        # Spawn concurrent add operations
        g1 = spawn(lambda: wallet_post(
            self, 'add-funds', 
            {"userId": self.user_id, "amount": add_amount}, 
            self.headers
        ))
        g2 = spawn(lambda: wallet_post(
            self, 'add-funds', 
            {"userId": self.user_id, "amount": add_amount}, 
            self.headers
        ))
        
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        
        _mark_result(r1)
        _mark_result(r2)
        
        # Verify final balance if both succeeded
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(2 * float(add_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(
                            f"Wallet balance inconsistent (double add): expected delta={expected_delta:.2f}, "
                            f"actual delta={actual_delta:.2f}"
                        )
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")
    
    @task(1)
    def wallet_double_deduct(self):
        """
        Test concurrent deduct operations.
        Creates race condition: two deduct operations on same wallet simultaneously.
        
        Expected outcome:
        - If both succeed: balance decreases by (2 * amount)
        - If one fails due to insufficient funds: that's OK
        """
        if not self.headers or not self.user_id:
            return
        
        # Get initial balance
        rbal0 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
        _mark_result(rbal0)
        
        try:
            bal0 = float(_json(rbal0).get("data", 0.0) or 0.0) if rbal0.status_code == 200 else 0.0
        except (ValueError, TypeError):
            bal0 = 0.0
        
        deduct_amount = "10.00"
        
        # Spawn concurrent deduct operations
        g1 = spawn(lambda: wallet_post(
            self, 'deduct-funds', 
            {"userId": self.user_id, "amount": deduct_amount}, 
            self.headers
        ))
        g2 = spawn(lambda: wallet_post(
            self, 'deduct-funds', 
            {"userId": self.user_id, "amount": deduct_amount}, 
            self.headers
        ))
        
        results = joinall([g1, g2])
        r1, r2 = results[0].value, results[1].value
        
        _mark_result(r1)
        _mark_result(r2)
        
        # Only verify balance if both deductions succeeded
        # (if one failed due to insufficient funds, that's expected behavior)
        if r1.status_code == 200 and r2.status_code == 200:
            rbal1 = wallet_get(self, 'balance', {"userId": self.user_id}, self.headers)
            _mark_result(rbal1)
            
            try:
                if rbal1.status_code == 200:
                    bal1 = float(_json(rbal1).get("data", bal0) or bal0)
                    expected_delta = round(-2 * float(deduct_amount), 2)
                    actual_delta = round(bal1 - bal0, 2)
                    
                    if abs(actual_delta - expected_delta) > 0.05:
                        rbal1.failure(
                            f"Wallet balance inconsistent (double deduct): expected delta={expected_delta:.2f}, "
                            f"actual delta={actual_delta:.2f}"
                        )
            except (ValueError, TypeError) as e:
                print(f"Error checking wallet balance: {e}")


class DriverUser(HttpUser):
    """
    Simulates driver behavior:
    - Accept available rides (creating race conditions with other drivers and rider cancellations)
    - Progress rides through states (ACCEPTED → ENROUTE → COMPLETED)
    """
    
    wait_time = between(0.2, 0.8)
    
    def on_start(self):
        """Initialize driver user session"""
        creds = random.choice(DRIVER_CREDENTIALS)
        self.headers, self.user_id = _ensure_user_ready(self, creds, "DRIVER")
        # If initialization fails, tasks will bail out early due to None checks
    
    @task(4)
    def accept_available_ride(self):
        """
        Test ride acceptance flow.
        Creates race condition: multiple drivers try to accept the same ride.
        
        Expected outcomes:
        - Exactly one driver succeeds in accepting each ride
        - Others get expected concurrency errors
        - After successful accept, ride is ACCEPTED with correct driver ID
        """
        if not self.headers or not self.user_id:
            return
        
        ride_id = None
        
        # Try to get a ride from the shared pool first (for race conditions)
        ride_id = _get_random_ride_from_pool()
        
        # If pool is empty, query for available rides
        if not ride_id:
            r = ride_get(self, 'available', {"driverId": self.user_id}, self.headers)
            _mark_result(r)
            
            if r.status_code != 200:
                return
            
            rides = _json(r).get("data") or []
            if not rides:
                return  # No available rides
            
            # Get first available ride
            ride_id = rides[0].get("id")
            if not ride_id:
                return
        
        # Attempt to accept the ride
        r2 = ride_post(
            self, 
            'accept', 
            {"rideId": ride_id, "driverId": self.user_id}, 
            self.headers
        )
        _mark_result(r2)
        
        # Verify post-accept state if accept succeeded
        if r2.status_code == 200:
            chk = _get_ride_details(self, self.headers, ride_id)
            
            if chk.status_code == 200:
                data = _json(chk).get("data") or {}
                status = _norm(data.get("status"))
                driver_id = data.get("driverId")
                
                # After successful accept, ride must be ACCEPTED and assigned to this driver
                if status != "ACCEPTED" or driver_id != self.user_id:
                    chk.failure(
                        f"Post-accept state invalid: status={data.get('status')}, "
                        f"driverId={driver_id} (expected {self.user_id})"
                    )
                else:
                    # With some probability, progress the ride through completion
                    if random.random() < 0.5:
                        self._progress_ride_to_completion(ride_id)
    
    def _progress_ride_to_completion(self, ride_id):
        """
        Progress a ride from ACCEPTED → ENROUTE → COMPLETED.
        
        Args:
            ride_id: ID of the ride to progress
        """
        # Update status to ENROUTE
        r3 = ride_post(
            self, 
            'update-status', 
            {"rideId": ride_id, "status": "ENROUTE"}, 
            self.headers
        )
        _mark_result(r3)
        
        if r3.status_code != 200:
            return  # Failed to update to ENROUTE
        
        # Complete the ride
        r4 = ride_post(self, 'complete', {"rideId": ride_id}, self.headers)
        _mark_result(r4)
        
        # Verify post-complete state if completion succeeded
        if r4.status_code == 200:
            chk2 = _get_ride_details(self, self.headers, ride_id)
            
            if chk2.status_code == 200:
                data2 = _json(chk2).get("data") or {}
                status2 = _norm(data2.get("status"))
                
                # After successful completion, ride must be COMPLETED
                if status2 != "COMPLETED":
                    chk2.failure(
                        f"Post-complete state invalid: status={data2.get('status')} "
                        f"(expected COMPLETED)"
                    )


if __name__ == "__main__":
    """
    Diagnostic script to verify all test users are properly set up.
    Run this before load testing to ensure backend is creating users/wallets correctly.
    
    Usage:
        python locustfile.py
    """
    import sys
    import requests
    
    print("\n" + "=" * 70)
    print("  GANG-OF-FOUR LOAD TEST - USER SETUP DIAGNOSTIC")
    print("=" * 70)
    print("\nVerifying all test users are properly configured...")
    print(f"Testing against: http://localhost:8080")
    print()
    
    # Mock HTTP client for standalone testing
    class MockHTTP:
        class Client:
            @staticmethod
            def request(method, url, data=None, headers=None, catch_response=False):
                full_url = f"http://localhost:8080{url}"
                try:
                    if method.upper() == "POST":
                        resp = requests.post(full_url, data=data, headers=headers)
                    else:
                        resp = requests.get(full_url, headers=headers)
                    
                    # Add mock methods for compatibility
                    resp.success = lambda: None
                    resp.failure = lambda msg: None
                    return resp
                except Exception as e:
                    print(f"Request failed: {e}")
                    raise
        
        client = Client()
    
    mock_http = MockHTTP()
    
    all_users = []
    all_users.extend([{**creds, "role": "RIDER"} for creds in RIDER_CREDENTIALS])
    all_users.extend([{**creds, "role": "DRIVER"} for creds in DRIVER_CREDENTIALS])
    
    success_count = 0
    failure_count = 0
    
    for user in all_users:
        email = user["email"]
        role = user["role"]
        
        print(f"[{role:6s}] {email:30s} ", end="", flush=True)
        
        # Try to set up user
        headers, user_id = _ensure_user_ready(mock_http, user, role)
        
        if headers and user_id:
            print("[OK] READY")
            success_count += 1
        else:
            print("[FAIL] FAILED")
            failure_count += 1
    
    print(f"  Results: {success_count}/{len(all_users)} users ready")
    
    if failure_count > 0:
        print(f"  - {failure_count} user(s) failed to initialize properly")
        sys.exit(1)
    else:
        sys.exit(0)
