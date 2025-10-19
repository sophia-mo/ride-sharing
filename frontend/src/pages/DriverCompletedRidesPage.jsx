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
  Badge,
} from '@chakra-ui/react';
import { API_ENDPOINTS } from '../config/api';

const DriverCompletedRidesPage = () => {
  const navigate = useNavigate();
  const { user, userRole } = useAppStore();
  const [isLoading, setIsLoading] = useState(true);
  const [completedRides, setCompletedRides] = useState([]);
  const [error, setError] = useState(null);

  // Get user ID from authenticated user
  const userId = user?.id || (userRole === 'driver' ? "driver_001" : "rider_001");
  const isDriver = userRole === 'driver';

  // Fetch completed and cancelled rides from API
  const fetchCompletedRides = async () => {
    try {
      const endpoint = isDriver
        ? API_ENDPOINTS.RIDES.DRIVER_HISTORY(userId)
        : API_ENDPOINTS.RIDES.HISTORY(userId);

      const response = await authenticatedFetch(endpoint);
      const data = await response.json();

      if (data.success) {
        // Filter only COMPLETED and CANCELLED status rides
        const completed = (data.data || []).filter(
          ride => ride.status === 'COMPLETED' || ride.status === 'CANCELLED'
        );
        setCompletedRides(completed);
      } else {
        setError(data.error || 'Failed to load completed rides');
      }
    } catch (error) {
      setError('Network error: Unable to fetch rides');
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    fetchCompletedRides();
  }, []);

  const getStatusColor = (status) => {
    switch (status) {
      case 'COMPLETED':
        return 'gray';
      case 'CANCELLED':
        return 'red';
      default:
        return 'gray';
    }
  };

  return (
    <Box p={6} maxW="1200px" mx="auto">
      <VStack spacing={6} align="stretch">
        <HStack justifyContent="space-between" alignItems="center">
          <Text fontSize="2xl" fontWeight="bold">
            Ride History
          </Text>
        </HStack>

        {isLoading ? (
          <Box textAlign="center" py={8}>
            <Spinner size="lg" />
            <Text color="gray.500" mt={4}>
              Loading ride history...
            </Text>
          </Box>
        ) : error ? (
          <Box textAlign="center" py={8}>
            <Text color="red.500" fontSize="lg">
              {error}
            </Text>
            <Button
              mt={4}
              colorScheme="blue"
              onClick={fetchCompletedRides}
            >
              Try Again
            </Button>
          </Box>
        ) : completedRides.length === 0 ? (
          <Box textAlign="center" py={8}>
            <Text color="gray.500" fontSize="lg">
              No ride history yet.
            </Text>
            <Text color="gray.400" mt={2}>
              Your completed and cancelled rides will appear here.
            </Text>
            <Button
              mt={4}
              colorScheme="blue"
              onClick={() => navigate(isDriver ? '/driver/rides' : '/rider/request')}
            >
              {isDriver ? 'View Available Rides' : 'Request a Ride'}
            </Button>
          </Box>
        ) : (
          <>
            <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={6}>
              {completedRides.map((ride) => (
                <Card.Root key={ride.id}>
                  <Card.Body>
                    <VStack spacing={3} align="stretch">
                      <HStack justifyContent="space-between" alignItems="flex-start">
                        <Text fontSize="md" fontWeight="semibold">
                          {ride.pickupPostcode} → {ride.destinationPostcode}
                        </Text>
                        <Badge colorPalette={getStatusColor(ride.status)}>
                          {ride.status}
                        </Badge>
                      </HStack>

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
                            {isDriver ? 'Fare Received:' : 'Fare Paid:'}
                          </Text>
                          <Text fontSize="sm" fontWeight="bold" color={ride.status === 'COMPLETED' ? (isDriver ? 'green.600' : 'red.600') : 'gray.600'}>
                            {ride.status === 'COMPLETED' ? (ride.formattedFare || `$${ride.fareEstimate}`) : 'N/A'}
                          </Text>
                        </HStack>

                        {ride.status === 'COMPLETED' && ride.formattedPaymentTime && (
                          <HStack>
                            <Text fontSize="sm" fontWeight="medium" color="gray.600">
                              Payment Time:
                            </Text>
                            <Text fontSize="sm">
                              {ride.formattedPaymentTime}
                            </Text>
                          </HStack>
                        )}

                        {isDriver && ride.riderName && (
                          <HStack>
                            <Text fontSize="sm" fontWeight="medium" color="gray.600">
                              Rider:
                            </Text>
                            <Text fontSize="sm">
                              {ride.riderName}
                            </Text>
                          </HStack>
                        )}

                        {!isDriver && ride.driverName && (
                          <HStack>
                            <Text fontSize="sm" fontWeight="medium" color="gray.600">
                              Driver:
                            </Text>
                            <Text fontSize="sm">
                              {ride.driverName}
                            </Text>
                          </HStack>
                        )}
                      </VStack>
                    </VStack>
                  </Card.Body>
                </Card.Root>
              ))}
            </SimpleGrid>

          </>
        )}
      </VStack>
    </Box>
  );
};

export default DriverCompletedRidesPage;
