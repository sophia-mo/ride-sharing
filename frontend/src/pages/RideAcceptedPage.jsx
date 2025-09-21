import React from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Box,
  VStack,
  Text,
  Button,
  Icon,
} from '@chakra-ui/react';
import { BiCheck } from 'react-icons/bi';

const RideAcceptedPage = () => {
  const navigate = useNavigate();

  const handleGoHome = () => {
    navigate('/driver');
  };

  return (
    <Box p={6} maxW="600px" mx="auto" textAlign="center">
      <VStack spacing={8} align="center">
        <Box
          bg="green.100"
          borderRadius="full"
          p={6}
        >
          <Icon as={BiCheck} boxSize="60px" color="green.500" />
        </Box>

        <VStack spacing={4}>
          <Text fontSize="3xl" fontWeight="bold" color="green.600">
            Ride Accepted!
          </Text>

          <Text fontSize="lg" color="gray.600" maxW="400px">
            You have successfully accepted the ride. The passenger will be notified and you'll receive pickup details shortly.
          </Text>
        </VStack>

        <Button
          colorScheme="blue"
          size="lg"
          onClick={handleGoHome}
          px={8}
        >
          Back to Home
        </Button>
      </VStack>
    </Box>
  );
};

export default RideAcceptedPage;