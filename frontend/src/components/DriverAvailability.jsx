import React, { useState, useEffect } from "react";
import "./DriverAvailability.css";

const DriverAvailability = () => {
  const [driverId, setDriverId] = useState("driver-001");
  const [selectedDays, setSelectedDays] = useState({
    MONDAY: false,
    TUESDAY: false,
    WEDNESDAY: false,
    THURSDAY: false,
    FRIDAY: false,
    SATURDAY: false,
    SUNDAY: false,
  });
  const [startTime, setStartTime] = useState("09:00");
  const [endTime, setEndTime] = useState("17:00");
  const [availabilities, setAvailabilities] = useState([]);
  const [message, setMessage] = useState({ type: "", text: "" });

  const daysOfWeek = [
    { key: "MONDAY", label: "Monday" },
    { key: "TUESDAY", label: "Tuesday" },
    { key: "WEDNESDAY", label: "Wednesday" },
    { key: "THURSDAY", label: "Thursday" },
    { key: "FRIDAY", label: "Friday" },
    { key: "SATURDAY", label: "Saturday" },
    { key: "SUNDAY", label: "Sunday" },
  ];

  const API_BASE = process.env.NODE_ENV === 'production' 
    ? "/gof/api/driver-availability" 
    : "http://localhost:8080/gof/api/driver-availability";

  useEffect(() => {
    loadAvailabilities();
  }, [driverId]);

  const showMessage = (type, text) => {
    setMessage({ type, text });
    setTimeout(() => setMessage({ type: "", text: "" }), 5000);
  };

  const handleDayChange = (day) => {
    setSelectedDays((prev) => ({
      ...prev,
      [day]: !prev[day],
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    const selectedDaysList = Object.keys(selectedDays).filter(
      (day) => selectedDays[day]
    );

    if (selectedDaysList.length === 0) {
      showMessage("error", "Please select at least one day of the week");
      return;
    }

    try {
      // Submit availability for each selected day
      const promises = selectedDaysList.map(async (dayOfWeek) => {
        const formData = new URLSearchParams({
          driverId,
          dayOfWeek,
          startTime,
          endTime,
        });

        const response = await fetch(API_BASE, {
          method: "POST",
          headers: {
            "Content-Type": "application/x-www-form-urlencoded",
          },
          body: formData,
        });

        return response.json();
      });

      const results = await Promise.all(promises);
      const failures = results.filter((result) => !result.success);

      if (failures.length === 0) {
        showMessage(
          "success",
          `Availability set for ${selectedDaysList.length} day(s)`
        );
        loadAvailabilities();
        // Reset selected days
        setSelectedDays({
          MONDAY: false,
          TUESDAY: false,
          WEDNESDAY: false,
          THURSDAY: false,
          FRIDAY: false,
          SATURDAY: false,
          SUNDAY: false,
        });
      } else {
        showMessage(
          "error",
          `Failed to set availability for some days: ${failures
            .map((f) => f.error)
            .join(", ")}`
        );
      }
    } catch (error) {
      showMessage("error", "Network error: " + error.message);
    }
  };

  const loadAvailabilities = async () => {
    if (!driverId) {
      showMessage("error", "Please enter a Driver ID");
      return;
    }

    try {
      const response = await fetch(
        `${API_BASE}?driverId=${encodeURIComponent(driverId)}`
      );
      const result = await response.json();

      if (result.success) {
        setAvailabilities(result.data || []);
        if (result.data && result.data.length > 0) {
          showMessage("success", result.message);
        }
      } else {
        showMessage("error", result.error);
        setAvailabilities([]);
      }
    } catch (error) {
      showMessage("error", "Network error: " + error.message);
      setAvailabilities([]);
    }
  };

  const clearAll = async () => {
    if (!driverId) {
      showMessage("error", "Please enter a Driver ID");
      return;
    }

    if (
      !window.confirm(
        "Are you sure you want to clear all availabilities for this driver?"
      )
    ) {
      return;
    }

    try {
      const response = await fetch(
        `${API_BASE}?driverId=${encodeURIComponent(driverId)}&action=clear-all`,
        {
          method: "DELETE",
        }
      );
      const result = await response.json();

      showMessage(
        result.success ? "success" : "error",
        result.success ? result.message : result.error
      );

      if (result.success) {
        loadAvailabilities();
      }
    } catch (error) {
      showMessage("error", "Network error: " + error.message);
    }
  };

  return (
    <div className="driver-availability-container">
      <h1>Driver Availability</h1>
      <h2>Set Driver Availability</h2>
      <form onSubmit={handleSubmit} className="availability-form">
        <div className="form-group">
          <label htmlFor="driverId">Driver ID:</label>
          <input
            type="text"
            id="driverId"
            value={driverId}
            onChange={(e) => setDriverId(e.target.value)}
            required
          />
        </div>

        <div className="form-group">
          <label>Days of Week:</label>
          <div className="days-grid">
            {daysOfWeek.map((day) => (
              <label key={day.key} className="day-checkbox">
                <input
                  type="checkbox"
                  checked={selectedDays[day.key]}
                  onChange={() => handleDayChange(day.key)}
                />
                {day.label}
              </label>
            ))}
          </div>
        </div>

        <div className="form-group">
          <label htmlFor="startTime">Start Time (HH:mm):</label>
          <input
            type="time"
            id="startTime"
            value={startTime}
            onChange={(e) => setStartTime(e.target.value)}
            required
          />
        </div>

        <div className="form-group">
          <label htmlFor="endTime">End Time (HH:mm):</label>
          <input
            type="time"
            id="endTime"
            value={endTime}
            onChange={(e) => setEndTime(e.target.value)}
            required
          />
        </div>

        <div className="button-group">
          <button type="submit">Set Availability</button>
          <button type="button" onClick={loadAvailabilities}>
            Load Availabilities
          </button>
          <button type="button" onClick={clearAll}>
            Clear All
          </button>
        </div>
      </form>

      {message.text && (
        <div className={`message ${message.type}`}>{message.text}</div>
      )}

      <h2>Current Availabilities</h2>
      <div className="availability-list">
        {availabilities.length === 0 ? (
          <p>No availabilities set for this driver.</p>
        ) : (
          availabilities.map((availability) => (
            <div key={availability.id} className="availability-item">
              <strong>{availability.dayOfWeek}</strong>:{availability.startTime}{" "}
              - {availability.endTime}({availability.durationHours} hours)
              <br />
              <small>ID: {availability.id}</small>
            </div>
          ))
        )}
      </div>
    </div>
  );
};

export default DriverAvailability;
