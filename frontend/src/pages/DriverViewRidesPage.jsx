import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  Card,
  SimpleGrid,
  Spinner,
  Portal,
  DialogRoot,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogBody,
  DialogFooter,
  DialogCloseTrigger,
} from '@chakra-ui/react';
import { BiX } from "react-icons/bi";

const DriverViewRidesPage = () => {
  const navigate = useNavigate();
  const [isAccepting, setIsAccepting] = useState(false);
  const [errorDialog, setErrorDialog] = useState({ open: false, message: '' });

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
      requestedDay: 'Tuesday',
      status: 'requested'
    },
    {
      id: 2,
      pickupLocation: '3006, Southbank',
      destination: '3124, Camberwell',
      fareEstimate: 22.75,
      requestedTime: '2025-01-15T14:15:00',
      requestedDay: 'Tuesday',
      status: 'enroute'
    },
    {
      id: 3,
      pickupLocation: '3121, Richmond',
      destination: '3182, St Kilda',
      fareEstimate: 18.25,
      requestedTime: '2025-01-16T08:45:00',
      requestedDay: 'Wednesday',
      status: 'requested'
    },
    {
      id: 4,
      pickupLocation: '3122, Hawthorn',
      destination: '3181, Prahran',
      fareEstimate: 12.00,
      requestedTime: '2025-01-18T12:00:00',
      requestedDay: 'Saturday',
      status: 'requested'
    },
    {
      id: 5,
      pickupLocation: '3056, Brunswick West',
      destination: '3161, Caulfield',
      fareEstimate: 28.90,
      requestedTime: '2025-01-19T20:30:00',
      requestedDay: 'Sunday',
      status: 'enroute'
    }
  ]); // TODO: add ride fetch logic

  const isRideAvailable = (ride) => {
    // If no availability set, treat as always available
    if (availabilities.length === 0) {
      return true;
    }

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

  const handleAcceptRide = async (rideId) => {
    setIsAccepting(true);

    try { // TODO: add Accept ride logic
      // Dummy server fetch - 3 second wait
      await new Promise(resolve => setTimeout(resolve, 3000));

      // Simulate random success/failure for testing
      const result = Math.random() > 0.5 ? { success: true } : { success: false, error: 'Server error: Unable to accept ride at this time' };

      if (result.success) {
        navigate('/driver/ride-accepted');
      } else {
        setErrorDialog({
          open: true,
          message: result.error || 'Failed to accept ride. Please try again.'
        });
      }
    } catch (error) {
      setErrorDialog({
        open: true,
        message: 'Network error: Please check your connection and try again.'
      });
    } finally {
      setIsAccepting(false);
    }
  };

  return (
    <Box p={6} maxW="1200px" mx="auto" position="relative">
      {/*Overlay spinner for accepting*/}
      {isAccepting && (
        <Portal>
          <Box
            position="fixed"
            top="0"
            left="0"
            right="0"
            bottom="0"
            bg="blackAlpha.600"
            display="flex"
            alignItems="center"
            justifyContent="center"
            zIndex="overlay"
          >
            <VStack spacing={4}>
              <Spinner size="xl" color="white" />
              <Text color="white" fontSize="lg">
                Accepting ride...
              </Text>
            </VStack>
          </Box>
        </Portal>
      )}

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
            {rides
              .filter((ride) => {
                // Only show rides that are available or have enroute status
                return ride.status === 'enroute' || isRideAvailable(ride);
              })
              .map((ride) => {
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

                      {ride.status === 'requested' && (
                        <Button
                          colorScheme="blue"
                          size="sm"
                          onClick={() => handleAcceptRide(ride.id)}
                        >
                          Accept Ride
                        </Button>
                      )}

                      {ride.status === 'enroute' && (
                        <Button
                          colorPalette="blue"
                          size="sm"
                        >
                          Enroute
                        </Button>
                      )}
                    </VStack>
                  </Card.Body>
                </Card.Root>
              );
            })}
          </SimpleGrid>
        )}
      </VStack>

      <DialogRoot open={errorDialog.open} onOpenChange={(e) => setErrorDialog({ open: e.open, message: '' })}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Ride Acceptance Failed</DialogTitle>
          </DialogHeader>
          <DialogBody>
            <Text>{errorDialog.message}</Text>
          </DialogBody>
          <DialogFooter>
            <DialogCloseTrigger asChild>
              <BiX />
            </DialogCloseTrigger>
          </DialogFooter>
        </DialogContent>
      </DialogRoot>
    </Box>
  );
};

export default DriverViewRidesPage;