import React from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Card,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import {BiCar, BiWallet} from 'react-icons/bi';

const RiderHomePage = () => {
  const navigate = useNavigate();

  return (
    <Box p={6} maxW="400px" mx="auto">
      <VStack spacing={4} align="stretch">
        <Text fontSize="2xl" fontWeight="bold">
          Rider Dashboard
        </Text>

        <Card.Root cursor="pointer" onClick={() => navigate('/rider/request')}>
          <Card.Body>
            <HStack spacing={3}>
              <BiCar size={24} />
              <Text>Request a Ride</Text>
            </HStack>
          </Card.Body>
        </Card.Root>

        <Card.Root cursor="pointer" onClick={() => navigate('/wallet')}>
          <Card.Body>
            <HStack spacing={3}>
              <BiWallet size={24} />
              <Text>To Wallet</Text>
            </HStack>
          </Card.Body>
        </Card.Root>
      </VStack>
    </Box>
  );
};

export default RiderHomePage;