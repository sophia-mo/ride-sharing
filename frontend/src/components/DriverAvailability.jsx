import React, { useState, useEffect, useCallback } from "react";
import {
  Box,
  VStack,
  HStack,
  Heading,
  Input,
  Checkbox,
  Button,
  Text,
  Flex
} from "@chakra-ui/react";

const DriverAvailability = () => {
  const [driverId, setDriverId] = useState("driver_001");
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

    // Environment-based API URL configuration
    const getApiBaseUrl = () => {
        const environment = process.env.REACT_APP_ENVIRONMENT || process.env.NODE_ENV;
        if (environment === 'development') {
            return "http://localhost:8080/api";
        }
        return "https://gof-api.onrender.com/api";
    };

    const API_BASE_URL = getApiBaseUrl();
    const API_BASE = `${API_BASE_URL}/driver-availability`;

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

  const loadAvailabilities = useCallback(async () => {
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
  }, [driverId, API_BASE]);

  useEffect(() => {
    loadAvailabilities();
  }, [loadAvailabilities]);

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
    <Box maxW="800px" mx="auto" p={6} minH="100vh">
      <VStack spacing={6} align="stretch">
        <Heading as="h1" size="xl" textAlign="center">
          Driver Availability
        </Heading>

        <Box p={6} border="1px" borderRadius="md">
          <Heading as="h2" size="md" mb={4}>
            Set Driver Availability
          </Heading>

          <form onSubmit={handleSubmit}>
            <VStack spacing={4} align="stretch">
              <Box>
                <Text mb={2} fontWeight="bold">Driver ID:</Text>
                <Input
                  type="text"
                  id="driverId"
                  value={driverId}
                  onChange={(e) => setDriverId(e.target.value)}
                  required
                />
              </Box>

              <Box>
                <Text mb={2} fontWeight="bold">Days of Week:</Text>
                <Flex wrap="wrap" gap={3} mt={2}>
                  {daysOfWeek.map((day) => (
                    <Checkbox.Root
                      key={day.key}
                      checked={selectedDays[day.key]}
                      onChange={() => handleDayChange(day.key)}
                    >
                      <Checkbox.HiddenInput />
                      <Checkbox.Control />
                      <Checkbox.Label>{day.label}</Checkbox.Label>
                    </Checkbox.Root>
                  ))}
                </Flex>
              </Box>

                <HStack spacing={4}>
                  <Box flex="1">
                    <Text mb={2} fontWeight="bold">Start Time (HH:mm):</Text>
                    <Input
                      type="time"
                      id="startTime"
                      value={startTime}
                      onChange={(e) => setStartTime(e.target.value)}
                      required
                    />
                  </Box>

                  <Box flex="1">
                    <Text mb={2} fontWeight="bold">End Time (HH:mm):</Text>
                    <Input
                      type="time"
                      id="endTime"
                      value={endTime}
                      onChange={(e) => setEndTime(e.target.value)}
                      required
                    />
                  </Box>
                </HStack>
              {/*Operation buttons*/}
              <Flex gap={3} wrap="wrap" pt={2}>
                <Button type="submit" flex="1" minW="120px">
                  Set Availability
                </Button>
                <Button type="button" onClick={loadAvailabilities} variant="outline" flex="1" minW="120px">
                  Load Availabilities
                </Button>
                <Button type="button" onClick={clearAll} variant="outline" flex="1" minW="120px">
                  Clear All
                </Button>
              </Flex>
            </VStack>
          </form>
        </Box>

        {/*--------Error messages--------*/}
        {message.text && (
          <Box
            p={4}
            borderRadius="md"
            border="1px"
            backgroundColor={message.type === "success" ? "green.50" : "red.50"}
            borderColor={message.type === "success" ? "green.200" : "red.200"}
            color={message.type === "success" ? "green.800" : "red.800"}
          >
            {message.text}
          </Box>
        )}

        {/*--------Existing Availabilities display--------*/}
        <Box p={6} border="1px" borderRadius="md">
          <Heading as="h2" size="md" mb={4}>
            Current Availabilities
          </Heading>

          {availabilities.length === 0 ? (
            <Text>No availabilities set for this driver.</Text>
          ) : (
            <VStack spacing={3} align="stretch">
              {availabilities.map((availability) => (
                <Box
                  key={availability.id}
                  p={4}
                  borderRadius="md"
                  border="1px"
                >
                  <Text fontWeight="bold">
                    {availability.dayOfWeek}: {availability.startTime} - {availability.endTime} ({availability.durationHours} hours)
                  </Text>
                  <Text fontSize="sm" mt={1}>
                    ID: {availability.id}
                  </Text>
                </Box>
              ))}
            </VStack>
          )}
        </Box>
      </VStack>
    </Box>
  );
};

export default DriverAvailability;
