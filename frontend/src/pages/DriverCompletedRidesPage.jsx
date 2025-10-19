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
  const { user } = useAppStore();
  const [isLoading, setIsLoading] = useState(true);
  const [completedRides, setCompletedRides] = useState([]);
  const [error, setError] = useState(null);

  // Get driver ID from authenticated user
  const driverId = user?.id || "driver_001";

  // Fetch completed and cancelled rides from API
  const fetchCompletedRides = async () => {
    try {
      const response = await authenticatedFetch(API_ENDPOINTS.RIDES.DRIVER_HISTORY(driverId));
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
            Completed Rides
          </Text>
        </HStack>

        {isLoading ? (
          <Box textAlign="center" py={8}>
            <Spinner size="lg" />
            <Text color="gray.500" mt={4}>
              Loading completed rides...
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
              No completed rides yet.
            </Text>
            <Text color="gray.400" mt={2}>
              Your completed and cancelled rides will appear here.
            </Text>
            <Button
              mt={4}
              colorScheme="blue"
              onClick={() => navigate('/driver/rides')}
            >
              View Available Rides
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
                            Fare:
                          </Text>
                          <Text fontSize="sm" fontWeight="bold" color="green.600">
                            {ride.formattedFare || `$${ride.fareEstimate}`}
                          </Text>
                        </HStack>

                        <HStack>
                          <Text fontSize="sm" fontWeight="medium" color="gray.600">
                            Duration:
                          </Text>
                          <Text fontSize="sm">
                            ~{ride.estimatedDuration || 'N/A'} minutes
                          </Text>
                        </HStack>

                        {ride.riderId && (
                          <HStack>
                            <Text fontSize="sm" fontWeight="medium" color="gray.600">
                              Rider ID:
                            </Text>
                            <Text fontSize="sm">
                              {ride.riderId}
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
