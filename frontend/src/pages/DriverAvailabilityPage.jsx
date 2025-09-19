import React, { useState, useEffect, useCallback } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  Input,
  Card,
  Separator,
  Badge,
  IconButton,
} from '@chakra-ui/react';
import { BiTrash, BiPlus } from 'react-icons/bi';
import useAppStore from '../store/useAppStore';

const DriverAvailabilityPage = () => {
  const { user } = useAppStore();
  const [availabilities, setAvailabilities] = useState([]);
  const [message, setMessage] = useState({ type: '', text: '' });
  const [isLoading, setIsLoading] = useState(false);

  const [newAvailability, setNewAvailability] = useState({
    startTime: '09:00',
    endTime: '17:00',
    days: []
  });

  const daysOfWeek = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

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
    setTimeout(() => setMessage({ type: '', text: '' }), 5000);
  };

  const handleDayToggle = (day) => {
    setNewAvailability(prev => ({
      ...prev,
      days: prev.days.includes(day)
        ? prev.days.filter(d => d !== day)
        : [...prev.days, day]
    }));
  };

  const handleAddAvailability = async () => {
    if (!newAvailability.startTime || !newAvailability.endTime || newAvailability.days.length === 0) {
      showMessage('error', 'Please fill in all fields and select at least one day');
      return;
    }

    setIsLoading(true);

    try {
      // Convert day names to uppercase to match backend enum
      const dayPromises = newAvailability.days.map(async (day) => {
        const dayOfWeek = day.toUpperCase();
        const formData = new URLSearchParams({
          driverId: user?.id ? `driver_${user.id.toString().padStart(3, '0')}` : 'driver_001',
          dayOfWeek,
          startTime: newAvailability.startTime,
          endTime: newAvailability.endTime,
        });

        const response = await fetch(API_BASE, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
          },
          body: formData,
        });

        return response.json();
      });

      const results = await Promise.all(dayPromises);
      const failures = results.filter((result) => !result.success);

      if (failures.length === 0) {
        showMessage('success', `Availability added for ${newAvailability.days.length} day(s)`);
        setNewAvailability({ startTime: '09:00', endTime: '17:00', days: [] });
        loadAvailabilities();
      } else {
        showMessage('error', `Failed to add some availabilities: ${failures.map(f => f.error).join(', ')}`);
      }
    } catch (error) {
      showMessage('error', 'Network error: ' + error.message);
    } finally {
      setIsLoading(false);
    }
  };

  const handleDeleteAvailability = async (id) => {
    if (!window.confirm('Are you sure you want to delete this availability?')) {
      return;
    }

    try {
      const response = await fetch(
        `${API_BASE}?availabilityId=${encodeURIComponent(id)}`,
        {
          method: 'DELETE',
        }
      );
      const result = await response.json();

      if (result.success) {
        showMessage('success', 'Availability deleted successfully');
        loadAvailabilities();
      } else {
        showMessage('error', result.error || 'Failed to delete availability');
      }
    } catch (error) {
      showMessage('error', 'Network error: ' + error.message);
    }
  };

  const loadAvailabilities = useCallback(async () => {
    const driverId = user?.id ? `driver_${user.id.toString().padStart(3, '0')}` : 'driver_001';

    try {
      const response = await fetch(
        `${API_BASE}?driverId=${encodeURIComponent(driverId)}`
      );
      const result = await response.json();

      if (result.success) {
        // Transform backend data to match UI format
        const transformedData = result.data.reduce((acc, availability) => {
          const existing = acc.find(item =>
            item.startTime === availability.startTime &&
            item.endTime === availability.endTime
          );

          if (existing) {
            existing.days.push(availability.dayOfWeek);
          } else {
            acc.push({
              id: availability.id,
              startTime: availability.startTime,
              endTime: availability.endTime,
              days: [availability.dayOfWeek],
              rawAvailabilities: [availability]
            });
          }

          return acc;
        }, []);

        setAvailabilities(transformedData);
      } else {
        showMessage('error', result.error || 'Failed to load availabilities');
        setAvailabilities([]);
      }
    } catch (error) {
      showMessage('error', 'Network error: ' + error.message);
      setAvailabilities([]);
    }
  }, [user?.id, API_BASE]);

  useEffect(() => {
    loadAvailabilities();
  }, [loadAvailabilities]);

  // const handleGridAvailabilityChange = (gridAvailability) => {
  //   console.log('Grid availability changed:', gridAvailability);
  //   // TODO: Integrate with main availability state (unimportant)
  // };

  return (
    <Box p={6} maxW="800px" mx="auto">
      <VStack spacing={6} align="stretch">
        <Text fontSize="2xl" fontWeight="bold">
          Driver Availability
        </Text>

        {/* Message Display */}
        {message.text && (
          <Box
            p={4}
            borderRadius="md"
            border="1px"
            backgroundColor={message.type === 'success' ? 'green.50' : 'red.50'}
            borderColor={message.type === 'success' ? 'green.200' : 'red.200'}
            color={message.type === 'success' ? 'green.800' : 'red.800'}
          >
            {message.text}
          </Box>
        )}

        {/* Current Availability List */}
        <Box>
          <Text fontSize="lg" fontWeight="semibold" mb={4}>
            Current Availability
          </Text>
          <VStack spacing={3} align="stretch">
            {availabilities.length === 0 ? (
              <Card.Root>
                <Card.Body>
                  <Text color="gray.500" textAlign="center">
                    No availability set. Add your available times below.
                  </Text>
                </Card.Body>
              </Card.Root>
            ) : (
              availabilities.map((availability) => (
                <Card.Root key={availability.id}>
                  <Card.Body>
                    <HStack justify="space-between">
                      <VStack align="start" spacing={2}>
                        <Text fontWeight="medium">
                          {availability.startTime} - {availability.endTime}
                        </Text>
                        <HStack spacing={2} flexWrap="wrap">
                          {availability.days.map((day) => (
                            <Badge key={day} colorScheme="blue" size="sm">
                              {day}
                            </Badge>
                          ))}
                        </HStack>
                      </VStack>
                      <IconButton
                        size="sm"
                        variant="ghost"
                        colorScheme="red"
                        onClick={() => handleDeleteAvailability(availability.id)}
                      >
                        <BiTrash />
                      </IconButton>
                    </HStack>
                  </Card.Body>
                </Card.Root>
              ))
            )}
          </VStack>
        </Box>

        <Separator />

        {/* Add New Availability */}
        <Box>
          <Text fontSize="lg" fontWeight="semibold" mb={4}>
            Add New Availability
          </Text>
          <Card.Root>
            <Card.Body>
              <VStack spacing={4} align="stretch">
                {/* Time Inputs */}
                <HStack spacing={4}>
                  <Box flex={1}>
                    <Text mb={2} fontSize="sm" fontWeight="medium">Start Time</Text>
                    <Input
                      type="time"
                      value={newAvailability.startTime}
                      onChange={(e) => setNewAvailability(prev => ({
                        ...prev,
                        startTime: e.target.value
                      }))}
                    />
                  </Box>
                  <Box flex={1}>
                    <Text mb={2} fontSize="sm" fontWeight="medium">End Time</Text>
                    <Input
                      type="time"
                      value={newAvailability.endTime}
                      onChange={(e) => setNewAvailability(prev => ({
                        ...prev,
                        endTime: e.target.value
                      }))}
                    />
                  </Box>
                </HStack>

                {/* Days Selection */}
                <Box>
                  <Text mb={3} fontSize="sm" fontWeight="medium">Days of Week</Text>
                  <HStack spacing={2} flexWrap="wrap">
                    {daysOfWeek.map((day) => (
                      <Button
                        key={day}
                        size="sm"
                        variant={newAvailability.days.includes(day) ? "solid" : "outline"}
                        colorScheme="blue"
                        onClick={() => handleDayToggle(day)}
                      >
                        {day.slice(0, 3)}
                      </Button>
                    ))}
                  </HStack>
                </Box>

                {/* Add Button */}
                <Button
                  colorScheme="green"
                  leftIcon={<BiPlus />}
                  onClick={handleAddAvailability}
                  isDisabled={!newAvailability.startTime || !newAvailability.endTime || newAvailability.days.length === 0 || isLoading}
                  loading={isLoading}
                >
                  {isLoading ? 'Adding...' : 'Add Availability'}
                </Button>
              </VStack>
            </Card.Body>
          </Card.Root>
        </Box>

        <Separator />

        {/* When2Meet Style Grid - Canvas Version */}
        {/*<Box>*/}
        {/*  <AvailabilityGridCanvas onAvailabilityChange={handleGridAvailabilityChange} />*/}
        {/*</Box>*/}
      </VStack>
    </Box>
  );
};

export default DriverAvailabilityPage;