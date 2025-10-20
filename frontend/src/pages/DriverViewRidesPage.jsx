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
  DialogBackdrop,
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
  const [isStarting, setIsStarting] = useState(false);
  const [isCompleting, setIsCompleting] = useState(false);
  const [isLoading, setIsLoading] = useState(true);
  const [errorDialog, setErrorDialog] = useState({ open: false, message: '' });
  const [successDialog, setSuccessDialog] = useState({ open: false, message: '', title: '' });

  const [availableRides, setAvailableRides] = useState([]);
  const [acceptedRides, setAcceptedRides] = useState([]);
  const [enrouteRides, setEnrouteRides] = useState([]);

  // Get driver ID from authenticated user
  const driverId = user?.id || "driver_001";

  // Fetch all driver rides from API
  const fetchDriverRides = async () => {
    try {
      // Fetch available rides (REQUESTED status)
      const availableResponse = await authenticatedFetch(API_ENDPOINTS.RIDES.AVAILABLE(driverId));
      const availableData = await availableResponse.json();

      // Fetch driver history (for ACCEPTED and ENROUTE)
      const historyResponse = await authenticatedFetch(API_ENDPOINTS.RIDES.DRIVER_HISTORY(driverId));
      const historyData = await historyResponse.json();

      if (availableData.success && historyData.success) {
        setAvailableRides(availableData.data || []);

        const history = historyData.data || [];
        setAcceptedRides(history.filter(ride => ride.status === 'ACCEPTED'));
        setEnrouteRides(history.filter(ride => ride.status === 'ENROUTE'));
      } else {
        setErrorDialog({
          open: true,
          message: availableData.error || historyData.error || 'Failed to load rides'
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
    fetchDriverRides();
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
        await fetchDriverRides();
        setSuccessDialog({
          open: true,
          title: 'Ride Accepted',
          message: 'You have successfully accepted the ride!'
        });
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

  const handleStartRide = async (rideId) => {
    setIsStarting(true);

    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.UPDATE_STATUS, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams({
          rideId: rideId,
          status: 'ENROUTE'
        })
      });

      const data = await response.json();

      if (data.success) {
        // Refresh the rides list after starting
        await fetchDriverRides();
        setSuccessDialog({
          open: true,
          title: 'Ride Started',
          message: 'The ride is now enroute!'
        });
      } else {
        setErrorDialog({
          open: true,
          message: data.error || 'Failed to start ride. Please try again.'
        });
      }
    } catch (error) {
      setErrorDialog({
        open: true,
        message: 'Network error: Please check your connection and try again.'
      });
    } finally {
      setIsStarting(false);
    }
  };

  const handleCompleteRide = async (rideId) => {
    setIsCompleting(true);

    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.COMPLETE, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams({
          rideId: rideId
        })
      });

      const data = await response.json();

      if (data.success) {
        // Refresh the rides list after completing
        await fetchDriverRides();
        setSuccessDialog({
          open: true,
          title: 'Ride Completed',
          message: 'The ride has been completed successfully! Payment has been processed.'
        });
      } else {
        setErrorDialog({
          open: true,
          message: data.error || 'Failed to complete ride. Please try again.'
        });
      }
    } catch (error) {
      setErrorDialog({
        open: true,
        message: 'Network error: Please check your connection and try again.'
      });
    } finally {
      setIsCompleting(false);
    }
  };

  const getStatusColor = (status) => {
    switch (status) {
      case 'ACCEPTED':
        return 'green';
      case 'REQUESTED':
        return 'blue';
      case 'ENROUTE':
        return 'orange';
      case 'COMPLETED':
        return 'gray';
      case 'CANCELLED':
        return 'red';
      default:
        return 'gray';
    }
  };

  return (
    <Box p={6} maxW="1200px" mx="auto" position="relative">
      {/* Overlay spinner for accepting */}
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

      {/* Overlay spinner for starting ride */}
      {isStarting && (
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
                Starting ride...
              </Text>
            </VStack>
          </Box>
        </Portal>
      )}

      {/* Overlay spinner for completing ride */}
      {isCompleting && (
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
                Completing ride...
              </Text>
            </VStack>
          </Box>
        </Portal>
      )}

      <VStack spacing={8} align="stretch">
        {isLoading ? (
          <Box textAlign="center" py={8}>
            <Spinner size="lg" />
            <Text color="gray.500" mt={4}>
              Loading rides...
            </Text>
          </Box>
        ) : (
          <>
            {/* Available Rides Section */}
            <Box>
              <Text fontSize="2xl" fontWeight="bold" mb={4}>
                Available Rides
              </Text>
              {availableRides.length === 0 ? (
                <Text color="gray.500" textAlign="center" py={4}>
                  No available rides at the moment.
                </Text>
              ) : (
                <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
                  {availableRides.map((ride) => (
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
                                Rider:
                              </Text>
                              <Text fontSize="sm">
                                {ride.riderName || 'N/A'}
                              </Text>
                            </HStack>
                          </VStack>

                          <Button
                            colorScheme="blue"
                            size="sm"
                            onClick={() => handleAcceptRide(ride.id)}
                          >
                            Accept Ride
                          </Button>
                        </VStack>
                      </Card.Body>
                    </Card.Root>
                  ))}
                </SimpleGrid>
              )}
            </Box>

            {/* Accepted Rides Section */}
            <Box>
              <Text fontSize="2xl" fontWeight="bold" mb={4}>
                Accepted Rides
              </Text>
              {acceptedRides.length === 0 ? (
                <Text color="gray.500" textAlign="center" py={4}>
                  No accepted rides at the moment.
                </Text>
              ) : (
                <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
                  {acceptedRides.map((ride) => (
                    <Card.Root key={ride.id}>
                      <Card.Body>
                        <VStack spacing={3} align="stretch">
                          <Text fontSize="md" fontWeight="semibold">
                            {ride.pickupPostcode} → {ride.destinationPostcode}
                          </Text>

                          <VStack spacing={2} align="stretch">
                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Requested:
                              </Text>
                              <Text fontSize="sm">
                                {ride.formattedRequestTime || 'N/A'}
                              </Text>
                            </HStack>

                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Fare:
                              </Text>
                              <Text fontSize="sm" fontWeight="bold" color="green.600">
                                {ride.formattedFare || `$${ride.fareEstimate}`}
                              </Text>
                            </HStack>

                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Rider:
                              </Text>
                              <Text fontSize="sm">
                                {ride.riderName || 'N/A'}
                              </Text>
                            </HStack>
                          </VStack>

                          <Button
                            colorPalette="orange"
                            size="sm"
                            onClick={() => handleStartRide(ride.id)}
                          >
                            Start Ride
                          </Button>
                        </VStack>
                      </Card.Body>
                    </Card.Root>
                  ))}
                </SimpleGrid>
              )}
            </Box>

            {/* Enroute Rides Section */}
            <Box>
              <Text fontSize="2xl" fontWeight="bold" mb={4}>
                Enroute Rides
              </Text>
              {enrouteRides.length === 0 ? (
                <Text color="gray.500" textAlign="center" py={4}>
                  No enroute rides at the moment.
                </Text>
              ) : (
                <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
                  {enrouteRides.map((ride) => (
                    <Card.Root key={ride.id}>
                      <Card.Body>
                        <VStack spacing={3} align="stretch">
                          <Text fontSize="md" fontWeight="semibold">
                            {ride.pickupPostcode} → {ride.destinationPostcode}
                          </Text>

                          <VStack spacing={2} align="stretch">
                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Requested:
                              </Text>
                              <Text fontSize="sm">
                                {ride.formattedRequestTime || 'N/A'}
                              </Text>
                            </HStack>

                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Fare:
                              </Text>
                              <Text fontSize="sm" fontWeight="bold" color="green.600">
                                {ride.formattedFare || `$${ride.fareEstimate}`}
                              </Text>
                            </HStack>

                            <HStack>
                              <Text fontSize="sm" fontWeight="medium" color="gray.600">
                                Rider:
                              </Text>
                              <Text fontSize="sm">
                                {ride.riderName || 'N/A'}
                              </Text>
                            </HStack>
                          </VStack>

                          <Button
                            colorPalette="green"
                            size="sm"
                            onClick={() => handleCompleteRide(ride.id)}
                          >
                            Complete Ride
                          </Button>
                        </VStack>
                      </Card.Body>
                    </Card.Root>
                  ))}
                </SimpleGrid>
              )}
            </Box>
          </>
        )}
      </VStack>

      {/* Error Dialog */}
      <DialogRoot open={errorDialog.open} onOpenChange={(e) => setErrorDialog({ open: e.open, message: '' })}>
        <DialogBackdrop />
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Error</DialogTitle>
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

      {/* Success Dialog */}
      <DialogRoot open={successDialog.open} onOpenChange={(e) => setSuccessDialog({ open: e.open, message: '', title: '' })}>
        <DialogBackdrop />
        <DialogContent
          position="fixed"
          top="50%"
          left="50%"
          transform="translate(-50%, -50%)"
          maxWidth="500px"
          width="90%"
        >
          <DialogHeader>
            <DialogTitle>{successDialog.title}</DialogTitle>
          </DialogHeader>
          <DialogBody>
            <Text>{successDialog.message}</Text>
          </DialogBody>
          <DialogFooter>
            <Button
              colorScheme="green"
              onClick={() => setSuccessDialog({ open: false, message: '', title: '' })}
            >
              OK
            </Button>
          </DialogFooter>
        </DialogContent>
      </DialogRoot>
    </Box>
  );
};

export default DriverViewRidesPage;