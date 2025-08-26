# Driver Availability API

## Overview
This is a REST API for managing driver availability in our ride-sharing application. Drivers can set their working hours for each day of the week.

## Base URL
```
http://localhost:8080/gof
```

## Endpoints

### 1. Get Driver Schedule
**GET** `/api/driver-availability?driverId={id}`

Returns all availability records for a driver.

**Example:**
```bash
GET /api/driver-availability?driverId=driver123
```

**Response:**
```json
{
  "success": true,
  "message": "Retrieved 2 availability records",
  "data": [
    {
      "id": "abc123",
      "driverId": "driver123",
      "dayOfWeek": "MONDAY",
      "startTime": "09:00",
      "endTime": "17:00",
      "durationHours": 8.0
    }
  ]
}
```

### 2. Add Availability
**POST** `/api/driver-availability`

Create new availability for a driver.

**Parameters:**
- `driverId` - driver ID (required)
- `dayOfWeek` - MONDAY, TUESDAY, etc. (required)
- `startTime` - format HH:mm (required)
- `endTime` - format HH:mm (required)

**Example:**
```bash
POST /api/driver-availability
driverId=driver123&dayOfWeek=MONDAY&startTime=09:00&endTime=17:00
```

### 3. Update Availability
**PUT** `/api/driver-availability?availabilityId={id}`

Update existing availability record.

**Parameters:** Same as POST endpoint

### 4. Delete Availability
**DELETE** `/api/driver-availability?availabilityId={id}`

Delete a specific availability record.

**Delete all for driver:**
```bash
DELETE /api/driver-availability?driverId=driver123&action=clear-all
```

## Business Rules
- Working hours must be between 06:00 and 23:00
- Minimum 10 hours per week
- Maximum 60 hours per week
- No overlapping times on same day

## Error Responses
```json
{
  "success": false,
  "error": "Error message here"
}
```

## Status Codes
- 200: Success
- 201: Created
- 400: Bad request
- 500: Server error

## Testing
Use the provided test script:
```bash
./test_api.sh
```

## Example Usage
```bash
# Add Monday availability
curl -X POST "http://localhost:8080/gof/api/driver-availability" \
  -d "driverId=driver123&dayOfWeek=MONDAY&startTime=09:00&endTime=17:00"

# Get all availability
curl "http://localhost:8080/gof/api/driver-availability?driverId=driver123"

# Delete availability
curl -X DELETE "http://localhost:8080/gof/api/driver-availability?availabilityId=abc123"
```