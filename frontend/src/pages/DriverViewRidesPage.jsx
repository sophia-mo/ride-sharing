import React, { useState } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  Card,
  SimpleGrid,
  Badge,
} from '@chakra-ui/react';

const DriverViewRidesPage = () => {
  const [availabilities] = useState([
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
  ]);// TODO: add availability fetch logic

  const [rides] = useState([
    {
      id: 1,
      pickupLocation: '3000, Melbourne CBD',
      destination: '3141, South Yarra',
      fareEstimate: 15.50,
      requestedTime: '2025-01-15T10:30:00',
      requestedDay: 'Tuesday'
    },
    {
      id: 2,
      pickupLocation: '3006, Southbank',
      destination: '3124, Camberwell',
      fareEstimate: 22.75,
      requestedTime: '2025-01-15T14:15:00',
      requestedDay: 'Tuesday'
    },
    {
      id: 3,
      pickupLocation: '3121, Richmond',
      destination: '3182, St Kilda',
      fareEstimate: 18.25,
      requestedTime: '2025-01-16T08:45:00',
      requestedDay: 'Wednesday'
    },
    {
      id: 4,
      pickupLocation: '3122, Hawthorn',
      destination: '3181, Prahran',
      fareEstimate: 12.00,
      requestedTime: '2025-01-18T12:00:00',
      requestedDay: 'Saturday'
    },
    {
      id: 5,
      pickupLocation: '3056, Brunswick West',
      destination: '3161, Caulfield',
      fareEstimate: 28.90,
      requestedTime: '2025-01-19T20:30:00',
      requestedDay: 'Sunday'
    }
  ]); // TODO: add ride fetch logic

  const isRideAvailable = (ride) => {
    const requestedTime = new Date(ride.requestedTime);
    const requestedHour = requestedTime.getHours();
    const requestedMinutes = requestedTime.getMinutes();
    const requestedTimeInMinutes = requestedHour * 60 + requestedMinutes;

    return availabilities.some(availability => {
      if (!availability.days.includes(ride.requestedDay)) {
        return false;
      }

      const [startHour, startMinutes] = availability.startTime.split(':').map(Number);
      const [endHour, endMinutes] = availability.endTime.split(':').map(Number);

      const startTimeInMinutes = startHour * 60 + startMinutes;
      const endTimeInMinutes = endHour * 60 + endMinutes;

      return requestedTimeInMinutes >= startTimeInMinutes && requestedTimeInMinutes <= endTimeInMinutes;
    });
  };

  const formatTime = (timeString) => {
    const time = new Date(timeString);
    return time.toLocaleTimeString('en-AU', {
      hour: '2-digit',
      minute: '2-digit'
    });
  };

  const handleAcceptRide = (rideId) => {
    console.log('Accepting ride:', rideId);
  };

  return (
    <Box p={6} maxW="1200px" mx="auto">
      <VStack spacing={6} align="stretch">
        <Text fontSize="2xl" fontWeight="bold">
          Available Rides
        </Text>

        {rides.length === 0 ? (
          <Text color="gray.500" textAlign="center" py={8}>
            No rides available at the moment.
          </Text>
        ) : (
          <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
            {rides.map((ride) => {
              const available = isRideAvailable(ride);
              return (
                <Card.Root key={ride.id}>
                  <Card.Body>
                    <VStack spacing={3} align="stretch">
                      <Text fontSize="md" fontWeight="semibold">
                        {ride.pickupLocation} → {ride.destination}
                      </Text>

                      <VStack spacing={2} align="stretch">

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Time:
                          </Text>
                          <Text fontSize="sm">
                            {formatTime(ride.requestedTime)} on {ride.requestedDay}
                          </Text>
                        </HStack>

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Fare:
                          </Text>
                          <Text fontSize="sm" fontWeight="bold" color="green.600">
                            £{ride.fareEstimate.toFixed(2)}
                          </Text>
                        </HStack>
                      </VStack>

                      <Button
                        colorScheme="blue"
                        size="sm"
                        disabled={!available}
                        onClick={() => handleAcceptRide(ride.id)}
                      >
                        {available ? "Accept Ride" : "Unavailable"}
                      </Button>
                    </VStack>
                  </Card.Body>
                </Card.Root>
              );
            })}
          </SimpleGrid>
        )}
      </VStack>
    </Box>
  );
};

export default DriverViewRidesPage;