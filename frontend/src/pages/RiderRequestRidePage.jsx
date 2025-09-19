import React, { useState } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  Card,
  SimpleGrid,
  Input,
  DialogRoot,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogBody,
  DialogFooter,
  DialogCloseTrigger,
} from '@chakra-ui/react';

const RiderRequestRidePage = () => {
  const [fromPostcode, setFromPostcode] = useState('');
  const [toPostcode, setToPostcode] = useState('');
  const [confirmDialog, setConfirmDialog] = useState({ open: false, fare: 0 });

  const [rides] = useState([
    {
      id: 1,
      pickupLocation: '3000, Melbourne CBD',
      destination: '3141, South Yarra',
      fareEstimate: 40.00,
      requestedTime: '2025-01-15T10:30:00',
      requestedDay: 'Tuesday',
      status: 'requested'
    },
    {
      id: 2,
      pickupLocation: '3006, Southbank',
      destination: '3124, Camberwell',
      fareEstimate: 40.00,
      requestedTime: '2025-01-15T14:15:00',
      requestedDay: 'Tuesday',
      status: 'confirmed'
    },
    {
      id: 3,
      pickupLocation: '3121, Richmond',
      destination: '3182, St Kilda',
      fareEstimate: 40.00,
      requestedTime: '2025-01-16T08:45:00',
      requestedDay: 'Wednesday',
      status: 'requested'
    },
    {
      id: 4,
      pickupLocation: '3045, Melbourne Airport',
      destination: '3181, Prahran',
      fareEstimate: 60.00,
      requestedTime: '2025-01-18T12:00:00',
      requestedDay: 'Saturday',
      status: 'requested'
    },
    {
      id: 5,
      pickupLocation: '3400, Bendigo',
      destination: '3161, Caulfield',
      fareEstimate: 500.00,
      requestedTime: '2025-01-19T20:30:00',
      requestedDay: 'Sunday',
      status: 'enroute'
    }
  ]);

  const calculateFare = (fromCode, toCode) => {
    const from = parseInt(fromCode);
    const to = parseInt(toCode);

    if (from === 3045 || to === 3045) {
      return 60.00;
    }

    if (from < 3000 || from > 3999 || to < 3000 || to > 3999) {
      return 500.00;
    }

    if ((from >= 3000 && from <= 3299) || (to >= 3000 && to <= 3299)) {
      return 40.00;
    }

    if ((from >= 3300 && from <= 3999) || (to >= 3300 && to <= 3999)) {
      return 220.00;
    }

    return 40.00;
  };

  const formatTime = (timeString) => {
    const time = new Date(timeString);
    return time.toLocaleTimeString('en-AU', {
      hour: '2-digit',
      minute: '2-digit'
    });
  };

  const handleRequestRide = () => {
    if (!fromPostcode || !toPostcode) {
      return;
    }

    if (fromPostcode.length !== 4 || toPostcode.length !== 4) {
      return;
    }

    const fare = calculateFare(fromPostcode, toPostcode);
    setConfirmDialog({ open: true, fare });
  };

  const handleConfirmRide = () => {
    setConfirmDialog({ open: false, fare: 0 });
    setFromPostcode('');
    setToPostcode('');
  };

  const getStatusColor = (status) => {
    switch (status) {
      case 'requested': return 'orange.500';
      case 'confirmed': return 'green.500';
      case 'enroute': return 'blue.500';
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

              <Button
                colorScheme="blue"
                onClick={handleRequestRide}
                disabled={!fromPostcode || !toPostcode || fromPostcode.length !== 4 || toPostcode.length !== 4}
              >
                Request
              </Button>
            </VStack>
          </Card.Body>
        </Card.Root>

        <Text fontSize="xl" fontWeight="bold">
          Your Rides
        </Text>

        {rides.length === 0 ? (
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
                          ${ride.fareEstimate.toFixed(2)}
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
                    </VStack>
                  </VStack>
                </Card.Body>
              </Card.Root>
            ))}
          </SimpleGrid>
        )}
      </VStack>

      <DialogRoot open={confirmDialog.open} onOpenChange={(e) => setConfirmDialog({ open: e.open, fare: confirmDialog.fare })}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Confirm Ride Request</DialogTitle>
          </DialogHeader>
          <DialogBody>
            <VStack spacing={3} align="stretch">
              <Text>From: {fromPostcode}</Text>
              <Text>To: {toPostcode}</Text>
              <Text fontSize="lg" fontWeight="bold" color="green.600">
                Estimated Fare: ${confirmDialog.fare.toFixed(2)}
              </Text>
              <Text color="gray.600" fontSize="sm">
                Do you want to proceed with this ride request?
              </Text>
            </VStack>
          </DialogBody>
          <DialogFooter>
            <DialogCloseTrigger asChild>
              <Button variant="outline" mr={3}>
                Cancel
              </Button>
            </DialogCloseTrigger>
            <Button colorScheme="blue" onClick={handleConfirmRide}>
              Confirm Request
            </Button>
          </DialogFooter>
        </DialogContent>
      </DialogRoot>
    </Box>
  );
};

export default RiderRequestRidePage;