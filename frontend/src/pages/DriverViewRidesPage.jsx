import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import useAppStore from '../store/useAppStore';
import { authenticatedFetch } from '../utils/apiClient';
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
import { API_ENDPOINTS } from '../config/api';
import { BiX } from "react-icons/bi";

const DriverViewRidesPage = () => {
  const navigate = useNavigate();
  const { user } = useAppStore();
  const [isAccepting, setIsAccepting] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [errorDialog, setErrorDialog] = useState({ open: false, message: '' });

  const [rides, setRides] = useState([]);

  // Get driver ID from authenticated user
  const driverId = user?.id || "driver_001";

  // Fetch available rides from API
  const fetchAvailableRides = async () => {
    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.AVAILABLE(driverId));
      const data = await response.json();

      if (data.success) {
        setRides(data.data || []);
      } else {
        setErrorDialog({
          open: true,
          message: data.error || 'Failed to load rides'
        });
      }
    } catch (error) {
      setErrorDialog({
        open: true,
        message: 'Network error: Unable to fetch rides'
      });
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchAvailableRides();
  }, []);

  const handleAcceptRide = async (rideId) => {
    setIsAccepting(true);

    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.ACCEPT, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams({
          rideId: rideId,
          driverId: driverId
        })
      });

      const data = await response.json();

      if (data.success) {
        // Refresh the rides list after accepting
        await fetchAvailableRides();
        navigate('/driver/ride-accepted');
      } else {
        setErrorDialog({
          open: true,
          message: data.error || 'Failed to accept ride. Please try again.'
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

        {isLoading ? (
          <Box textAlign="center" py={8}>
            <Spinner size="lg" />
            <Text color="gray.500" mt={4}>
              Loading rides...
            </Text>
          </Box>
        ) : rides.length === 0 ? (
          <Text color="gray.500" textAlign="center" py={8}>
            No rides available at the moment.
          </Text>
        ) : (
          <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
            {rides.map((ride) => (
                <Card.Root key={ride.id}>
                  <Card.Body>
                    <VStack spacing={3} align="stretch">
                      <Text fontSize="md" fontWeight="semibold">
                        {ride.pickupPostcode} → {ride.destinationPostcode}
                      </Text>

                      <VStack spacing={2} align="stretch">
                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Time:
                          </Text>
                          <Text fontSize="sm">
                            {ride.formattedRequestTime}
                          </Text>
                        </HStack>

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Fare:
                          </Text>
                          <Text fontSize="sm" fontWeight="bold" color="green.600">
                            {ride.formattedFare}
                          </Text>
                        </HStack>

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Duration:
                          </Text>
                          <Text fontSize="sm">
                            ~{ride.estimatedDuration} minutes
                          </Text>
                        </HStack>

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Status:
                          </Text>
                          <Text fontSize="sm" textTransform="capitalize">
                            {ride.status}
                          </Text>
                        </HStack>
                      </VStack>

                      {ride.status === 'REQUESTED' && (
                        <Button
                          colorScheme="blue"
                          size="sm"
                          onClick={() => handleAcceptRide(ride.id)}
                        >
                          Accept Ride
                        </Button>
                      )}

                      {ride.status === 'ACCEPTED' && (
                        <Button
                          colorPalette="green"
                          size="sm"
                          disabled
                        >
                          Accepted
                        </Button>
                      )}
                    </VStack>
                  </Card.Body>
                </Card.Root>
              ))}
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