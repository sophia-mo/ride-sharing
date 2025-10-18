import React, { useState, useEffect } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  Card,
  SimpleGrid,
  Input,
  Spinner,
  Portal,
} from '@chakra-ui/react';
import { API_ENDPOINTS } from '../config/api';
import useAppStore from '../store/useAppStore';
import { authenticatedFetch } from '../utils/apiClient';

// Simple custom popup component with centered overlay
const SimplePopup = ({ isOpen, onClose, title, children, footerButtons }) => {
  if (!isOpen) return null;

  return (
    <Portal>
      {/* Backdrop overlay */}
      <Box
        position="fixed"
        top="0"
        left="0"
        width="100vw"
        height="100vh"
        backgroundColor="rgba(0, 0, 0, 0.6)"
        display="flex"
        alignItems="center"
        justifyContent="center"
        zIndex="modal"
        onClick={onClose}
      >
        {/* Dialog content - centered */}
        <Box
          bg="white"
          _dark={{ bg: "gray.800" }}
          borderRadius="lg"
          padding="6"
          maxWidth="500px"
          minWidth="320px"
          boxShadow="2xl"
          onClick={(e) => e.stopPropagation()}
          mx="4"
        >
          {title && (
            <Box mb="4" pb="3" borderBottom="1px solid" borderColor="gray.200" _dark={{ borderColor: "gray.600" }}>
              <Text fontSize="xl" fontWeight="bold">
                {title}
              </Text>
            </Box>
          )}
          <Box mb="4">
            {children}
          </Box>
          {footerButtons && (
            <Box pt="4" borderTop="1px solid" borderColor="gray.200" _dark={{ borderColor: "gray.600" }}>
              <HStack spacing="3" justifyContent="flex-end">
                {footerButtons}
              </HStack>
            </Box>
          )}
        </Box>
      </Box>
    </Portal>
  );
};

const RiderRequestRidePage = () => {
  const { user } = useAppStore();
  const [fromPostcode, setFromPostcode] = useState('');
  const [toPostcode, setToPostcode] = useState('');

  // Dialog states
  const [confirmDialog, setConfirmDialog] = useState({ open: false, fare: 0, zoneDescription: '' });
  const [errorDialog, setErrorDialog] = useState({ open: false, message: '' });
  const [successDialog, setSuccessDialog] = useState({ open: false, message: '' });
  const [cancelDialog, setCancelDialog] = useState({ open: false, rideId: '', pickup: '', destination: '' });
  const [isLoadingRides, setIsLoadingRides] = useState(true);
  const [isRequestingRide, setIsRequestingRide] = useState(false);
  const [isCancellingRide, setIsCancellingRide] = useState(false);
  const [rides, setRides] = useState([]);

  // Scheduling options
  const [rideType, setRideType] = useState('immediate'); // 'immediate' or 'scheduled'
  const [scheduledDate, setScheduledDate] = useState('');
  const [scheduledTime, setScheduledTime] = useState('');

  // Get rider ID from authenticated user
  const riderId = user?.id || "rider_001";

  // Fetch ride history from API
  const fetchRideHistory = async () => {
    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.HISTORY(riderId));
      const data = await response.json();

      if (data.success) {
        setRides(data.data || []);
      } else {
        setErrorDialog({
          open: true,
          message: data.error || 'Failed to load ride history'
        });
      }
    } catch (error) {
      setErrorDialog({
        open: true,
        message: 'Network error: Unable to fetch ride history'
      });
    } finally {
      setIsLoadingRides(false);
    }
  };

  // Get fare estimate from API
  const getFareEstimate = async (pickup, destination) => {
    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.FARE_ESTIMATE(pickup, destination));
      const data = await response.json();

      if (data.success) {
        return {
          fare: parseFloat(data.data),
          zoneDescription: data.message
        };
      } else {
        // Check if it's a postcode error and provide helpful suggestions
        if (data.error && data.error.includes('postcode')) {
          const suggestions = 'Available postcodes include: 3000 (Melbourne CBD), 3141 (South Yarra), 3182 (St Kilda), 3045 (Melbourne Airport), 3400 (Bendigo), 2000 (Sydney CBD), 4000 (Brisbane CBD)';
          throw new Error(`${data.error}. ${suggestions}`);
        }
        throw new Error(data.error || 'Failed to calculate fare');
      }
    } catch (error) {
      if (error.message.includes('Available postcodes')) {
        throw error; // Re-throw our enhanced error message
      }
      throw new Error('Network error: Unable to calculate fare');
    }
  };

  useEffect(() => {
    fetchRideHistory();
  }, []);

  const handleRequestRide = async () => {
    // Validate required fields
    if (!fromPostcode || !toPostcode) {
      setErrorDialog({ open: true, message: 'Please enter both pickup and destination postcodes' });
      return;
    }

    if (fromPostcode.length !== 4 || toPostcode.length !== 4) {
      setErrorDialog({ open: true, message: 'Please enter valid 4-digit postcodes' });
      return;
    }

    // Validate scheduled ride fields
    if (rideType === 'scheduled' && (!scheduledDate || !scheduledTime)) {
      setErrorDialog({ open: true, message: 'Please select both date and time for scheduled rides' });
      return;
    }

    try {
      const { fare, zoneDescription } = await getFareEstimate(fromPostcode, toPostcode);
      setConfirmDialog({ open: true, fare, zoneDescription });
    } catch (error) {
      setErrorDialog({ open: true, message: error.message });
    }
  };

  const handleConfirmRide = async () => {
    setIsRequestingRide(true);

    try {
      // Prepare request parameters
      const requestParams = {
        riderId: riderId,
        pickup: fromPostcode,
        destination: toPostcode
      };

      // Add scheduled time if this is a scheduled ride
      if (rideType === 'scheduled' && scheduledDate && scheduledTime) {
        const scheduledDateTime = `${scheduledDate}T${scheduledTime}`;
        requestParams.scheduledTime = scheduledDateTime;
      }

      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.REQUEST, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams(requestParams)
      });

      const data = await response.json();

      if (data.success) {
        // Close confirm dialog first
        setConfirmDialog({ open: false, fare: 0, zoneDescription: '' });

        // Show success message
        const rideTypeText = rideType === 'scheduled' ? 'scheduled ride' : 'immediate ride';
        setSuccessDialog({
          open: true,
          message: `Your ${rideTypeText} has been requested successfully! You can track its status in your ride history below.`
        });

        // Refresh ride history after successful request
        await fetchRideHistory();

        // Reset form fields
        setFromPostcode('');
        setToPostcode('');
        setRideType('immediate');
        setScheduledDate('');
        setScheduledTime('');
      } else {
        // Close confirm dialog and show error
        setConfirmDialog({ open: false, fare: 0, zoneDescription: '' });
        setErrorDialog({ open: true, message: data.error || 'Failed to request ride' });
      }
    } catch (error) {
      // Close confirm dialog and show error
      setConfirmDialog({ open: false, fare: 0, zoneDescription: '' });
      setErrorDialog({ open: true, message: 'Network error: Unable to request ride' });
    } finally {
      setIsRequestingRide(false);
    }
  };

  const handleCancelRide = async () => {
    setIsCancellingRide(true);

    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.CANCEL, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams({
          rideId: cancelDialog.rideId
        })
      });

      const data = await response.json();

      if (data.success) {
        // Close cancel dialog
        setCancelDialog({ open: false, rideId: '', pickup: '', destination: '' });

        // Show success message
        setSuccessDialog({
          open: true,
          message: 'Your ride has been cancelled successfully.'
        });

        // Refresh ride history
        await fetchRideHistory();
      } else {
        // Close cancel dialog and show error
        setCancelDialog({ open: false, rideId: '', pickup: '', destination: '' });
        setErrorDialog({ open: true, message: data.error || 'Failed to cancel ride' });
      }
    } catch (error) {
      // Close cancel dialog and show error
      setCancelDialog({ open: false, rideId: '', pickup: '', destination: '' });
      setErrorDialog({ open: true, message: 'Network error: Unable to cancel ride' });
    } finally {
      setIsCancellingRide(false);
    }
  };

  const getStatusColor = (status) => {
    switch (status) {
      case 'REQUESTED': return 'orange.500';
      case 'ACCEPTED': return 'green.500';
      case 'ENROUTE': return 'blue.500';
      case 'COMPLETED': return 'green.600';
      case 'CANCELLED': return 'red.500';
      default: return 'gray.500';
    }
  };

  return (
    <Box p={6} maxW="1200px" mx="auto">
      <VStack spacing={6} align="stretch">
        <Text fontSize="2xl" fontWeight="bold">
          Request a Ride
        </Text>

        <Card.Root>
          <Card.Body>
            <VStack spacing={4} align="stretch">
              <Text fontSize="lg" fontWeight="semibold">
                New Ride Request
              </Text>

              <HStack spacing={4}>
                <VStack spacing={2} align="stretch">
                  <Text fontSize="sm" fontWeight="medium">From (4-digit postcode)</Text>
                  <Input
                    value={fromPostcode}
                    onChange={(e) => setFromPostcode(e.target.value)}
                    placeholder="e.g. 3000"
                    maxLength={4}
                  />
                </VStack>

                <VStack spacing={2} align="stretch">
                  <Text fontSize="sm" fontWeight="medium">To (4-digit postcode)</Text>
                  <Input
                    value={toPostcode}
                    onChange={(e) => setToPostcode(e.target.value)}
                    placeholder="e.g. 3141"
                    maxLength={4}
                  />
                </VStack>
              </HStack>

              <VStack spacing={3} align="stretch">
                <Text fontSize="sm" fontWeight="medium">Ride Type</Text>
                <HStack spacing={4}>
                  <Button
                    variant={rideType === 'immediate' ? 'solid' : 'outline'}
                    colorScheme={rideType === 'immediate' ? 'blue' : 'gray'}
                    onClick={() => setRideType('immediate')}
                    size="sm"
                  >
                    Book now (immediate ride)
                  </Button>
                  <Button
                    variant={rideType === 'scheduled' ? 'solid' : 'outline'}
                    colorScheme={rideType === 'scheduled' ? 'blue' : 'gray'}
                    onClick={() => setRideType('scheduled')}
                    size="sm"
                  >
                    Schedule for later
                  </Button>
                </HStack>
              </VStack>

              {rideType === 'scheduled' && (
                <VStack spacing={3} align="stretch">
                  <HStack spacing={4}>
                    <VStack spacing={2} align="stretch" flex={1}>
                      <Text fontSize="sm" fontWeight="medium">Date</Text>
                      <Input
                        type="date"
                        value={scheduledDate}
                        onChange={(e) => setScheduledDate(e.target.value)}
                        min={new Date().toISOString().split('T')[0]}
                      />
                    </VStack>
                    <VStack spacing={2} align="stretch" flex={1}>
                      <Text fontSize="sm" fontWeight="medium">Time</Text>
                      <Input
                        type="time"
                        value={scheduledTime}
                        onChange={(e) => setScheduledTime(e.target.value)}
                      />
                    </VStack>
                  </HStack>
                  <Text fontSize="xs" color="gray.600">
                    Rides can be scheduled at any time, up to 30 days in advance. Availability depends on drivers' schedules.
                  </Text>
                </VStack>
              )}

              <Button
                colorScheme="blue"
                onClick={handleRequestRide}
                disabled={
                  !fromPostcode ||
                  !toPostcode ||
                  fromPostcode.length !== 4 ||
                  toPostcode.length !== 4 ||
                  (rideType === 'scheduled' && (!scheduledDate || !scheduledTime))
                }
              >
                Request
              </Button>
            </VStack>
          </Card.Body>
        </Card.Root>

        <Text fontSize="xl" fontWeight="bold">
          Your Rides
        </Text>

        {isLoadingRides ? (
          <Box textAlign="center" py={8}>
            <Spinner size="lg" />
            <Text color="gray.500" mt={4}>
              Loading rides...
            </Text>
          </Box>
        ) : rides.length === 0 ? (
          <Text color="gray.500" textAlign="center" py={8}>
            No rides found.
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
                        <Text
                          fontSize="sm"
                          fontWeight="bold"
                          color={getStatusColor(ride.status)}
                          textTransform="capitalize"
                        >
                          {ride.status.replace('_', ' ')}
                        </Text>
                      </HStack>

                      {ride.driverId && (
                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Driver:
                          </Text>
                          <Text fontSize="sm">
                            {ride.driverId}
                          </Text>
                        </HStack>
                      )}
                    </VStack>

                    {/* Cancel button for REQUESTED and ACCEPTED rides */}
                    {(ride.status === 'REQUESTED' || ride.status === 'ACCEPTED') && (
                      <Button
                        colorScheme="red"
                        size="sm"
                        onClick={() => setCancelDialog({
                          open: true,
                          rideId: ride.id,
                          pickup: ride.pickupPostcode,
                          destination: ride.destinationPostcode
                        })}
                      >
                        Cancel Ride
                      </Button>
                    )}
                  </VStack>
                </Card.Body>
              </Card.Root>
            ))}
          </SimpleGrid>
        )}
      </VStack>

      {/* Cancel Confirmation Dialog */}
      <SimplePopup
        isOpen={cancelDialog.open}
        onClose={() => setCancelDialog({ open: false, rideId: '', pickup: '', destination: '' })}
        title="Cancel Ride"
        footerButtons={[
          <Button
            key="no"
            variant="outline"
            disabled={isCancellingRide}
            onClick={() => setCancelDialog({ open: false, rideId: '', pickup: '', destination: '' })}
          >
            No, Keep Ride
          </Button>,
          <Button
            key="yes"
            colorScheme="red"
            onClick={handleCancelRide}
            disabled={isCancellingRide}
          >
            {isCancellingRide ? 'Cancelling...' : 'Yes, Cancel Ride'}
          </Button>
        ]}
      >
        <VStack spacing={3} align="stretch">
          <Text>Are you sure you want to cancel this ride?</Text>
          <Text>From: {cancelDialog.pickup}</Text>
          <Text>To: {cancelDialog.destination}</Text>
          <Text color="red.600" fontSize="sm" fontWeight="medium">
            This action cannot be undone.
          </Text>
        </VStack>
      </SimplePopup>

      <SimplePopup
        isOpen={confirmDialog.open}
        onClose={() => setConfirmDialog({ open: false, fare: 0, zoneDescription: '' })}
        title="Confirm Ride Request"
        footerButtons={[
          <Button
            key="cancel"
            variant="outline"
            disabled={isRequestingRide}
            onClick={() => setConfirmDialog({ open: false, fare: 0, zoneDescription: '' })}
          >
            Cancel
          </Button>,
          <Button
            key="confirm"
            colorScheme="blue"
            onClick={handleConfirmRide}
            disabled={isRequestingRide}
          >
            {isRequestingRide ? 'Requesting...' : 'Confirm Request'}
          </Button>
        ]}
      >
        <VStack spacing={3} align="stretch">
          <Text>From: {fromPostcode}</Text>
          <Text>To: {toPostcode}</Text>
          <Text fontSize="lg" fontWeight="bold" color="green.600">
            Estimated Fare: ${confirmDialog.fare ? confirmDialog.fare.toFixed(2) : '0.00'}
          </Text>
          {confirmDialog.zoneDescription && (
            <Text color="gray.600" fontSize="sm" fontStyle="italic">
              {confirmDialog.zoneDescription}
            </Text>
          )}
          {rideType === 'scheduled' && scheduledDate && scheduledTime && (
            <Text fontSize="md" fontWeight="medium" color="blue.600">
              Scheduled for: {new Date(`${scheduledDate}T${scheduledTime}`).toLocaleString('en-AU', {
                year: 'numeric',
                month: 'short',
                day: 'numeric',
                hour: '2-digit',
                minute: '2-digit',
                timeZone: 'Australia/Melbourne'
              })} (Melbourne time)
            </Text>
          )}
          {rideType === 'immediate' && (
            <Text fontSize="md" fontWeight="medium" color="orange.600">
              Type: Immediate ride (now)
            </Text>
          )}
          <Text color="gray.600" fontSize="sm">
            Do you want to proceed with this ride request?
          </Text>
        </VStack>
      </SimplePopup>

      <SimplePopup
        isOpen={errorDialog.open}
        onClose={() => setErrorDialog({ open: false, message: '' })}
        title="Error"
        footerButtons={[
          <Button
            key="ok"
            colorScheme="red"
            onClick={() => setErrorDialog({ open: false, message: '' })}
          >
            OK
          </Button>
        ]}
      >
        <Text>{errorDialog.message}</Text>
      </SimplePopup>

      <SimplePopup
        isOpen={successDialog.open}
        onClose={() => setSuccessDialog({ open: false, message: '' })}
        title="Success"
        footerButtons={[
          <Button
            key="ok"
            colorScheme="green"
            onClick={() => setSuccessDialog({ open: false, message: '' })}
          >
            OK
          </Button>
        ]}
      >
        <Text>{successDialog.message}</Text>
      </SimplePopup>
    </Box>
  );
};

export default RiderRequestRidePage;