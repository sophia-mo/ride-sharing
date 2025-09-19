import React, { useState } from 'react';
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
// import AvailabilityGridCanvas from '../components/ui/AvailabilityGridCanvas';
// TODO: add feedback from actions

const DriverAvailabilityPage = () => {
  const [availabilities, setAvailabilities] = useState([
    {
      id: 1,
      startTime: '09:00',
      endTime: '17:00',
      days: ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday']
    },
    {
      id: 2,
      startTime: '10:00',
      endTime: '14:00',
      days: ['Saturday']
    }
  ]); // TODO: replace with data fetch logic

  const [newAvailability, setNewAvailability] = useState({
    startTime: '09:00',
    endTime: '17:00',
    days: []
  });

  const daysOfWeek = ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

  const handleDayToggle = (day) => {
    setNewAvailability(prev => ({
      ...prev,
      days: prev.days.includes(day)
        ? prev.days.filter(d => d !== day)
        : [...prev.days, day]
    }));
  };

  const handleAddAvailability = () => {
    if (newAvailability.startTime && newAvailability.endTime && newAvailability.days.length > 0) {
      setAvailabilities(prev => [...prev, {
        id: Date.now(),
        ...newAvailability
      }]);
      setNewAvailability({ startTime: '09:00', endTime: '17:00', days: [] });
    }
    // TODO: add creation/update logic.
  };

  const handleDeleteAvailability = (id) => {
    setAvailabilities(prev => prev.filter(item => item.id !== id));
    // TODO: add deletion logic
  };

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
                  isDisabled={!newAvailability.startTime || !newAvailability.endTime || newAvailability.days.length === 0}
                >
                  Add Availability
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