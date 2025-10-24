import React, { useState, useEffect } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Card,
  Button,
  Input,
  Spinner,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import { BiWallet, BiPlus } from 'react-icons/bi';
import useAppStore from '../store/useAppStore';
import { authenticatedFetch } from '../utils/apiClient';
import { toaster } from '../components/ui/toaster';
import { API_BASE_URL } from '../config/api';

const WalletPage = () => {
  const navigate = useNavigate();
  const { user, userRole } = useAppStore();

  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);
  const [addingFunds, setAddingFunds] = useState(false);
  const [amount, setAmount] = useState('');
  const [showAddFundsForm, setShowAddFundsForm] = useState(false);

  // Check if user can add funds (riders only)
  const canAddFunds = userRole === 'rider';

  // Fetch wallet information
  const fetchWallet = async () => {
    try {
      setLoading(true);
      console.log('Fetching wallet for user:', user.id);
      const response = await authenticatedFetch(`${API_BASE_URL}/wallet?action=view&userId=${user.id}`);
      console.log('Wallet response status:', response.status);
      const data = await response.json();
      console.log('Wallet data:', data);

      if (data.success) {
        setWallet(data.data);
      } else {
        console.error('Wallet error:', data.error);
        toaster.create({
          title: 'Error loading wallet',
          description: data.error || 'Failed to load wallet information',
          type: 'error',
          duration: 5000,
        });
      }
    } catch (error) {
      console.error('Error fetching wallet:', error);
      toaster.create({
        title: 'Error',
        description: 'Failed to load wallet information',
        type: 'error',
        duration: 5000,
      });
    } finally {
      setLoading(false);
    }
  };

  // Add funds to wallet
  const handleAddFunds = async (e) => {
    e.preventDefault();

    // Validate amount
    const amountValue = parseFloat(amount);
    if (isNaN(amountValue) || amountValue <= 0) {
      toaster.create({
        title: 'Invalid Amount',
        description: 'Please enter a valid positive amount',
        type: 'error',
        duration: 3000,
      });
      return;
    }

    try {
      setAddingFunds(true);
      const response = await authenticatedFetch(
        `${API_BASE_URL}/wallet?action=add-funds&userId=${user.id}&amount=${amountValue}`,
        { method: 'POST' }
      );
      const data = await response.json();

      if (data.success) {
        toaster.create({
          title: 'Success',
          description: `Successfully added ${wallet.currency} ${amountValue.toFixed(2)} to your wallet`,
          type: 'success',
          duration: 5000,
        });

        // Reset form and refresh wallet
        setAmount('');
        setShowAddFundsForm(false);
        await fetchWallet();
      } else {
        toaster.create({
          title: 'Error',
          description: data.error || 'Failed to add funds',
          type: 'error',
          duration: 5000,
        });
      }
    } catch (error) {
      console.error('Error adding funds:', error);
      toaster.create({
        title: 'Error',
        description: 'Failed to add funds',
        type: 'error',
        duration: 5000,
      });
    } finally {
      setAddingFunds(false);
    }
  };

  // Load wallet on component mount
  useEffect(() => {
    if (user && user.id) {
      fetchWallet();
    }
  }, [user]);

  if (loading) {
    return (
      <Box p={6} textAlign="center">
        <Spinner size="xl" />
        <Text mt={4}>Loading wallet...</Text>
      </Box>
    );
  }

  if (!wallet) {
    return (
      <Box p={6} maxW="600px" mx="auto">
        <Card.Root>
          <Card.Body>
            <VStack spacing={4}>
              <Text fontSize="xl" color="red.500">
                Wallet not found
              </Text>
              <Text>
                There was an issue loading your wallet. Please contact support.
              </Text>
            </VStack>
          </Card.Body>
        </Card.Root>
      </Box>
    );
  }

  return (
    <Box p={6} maxW="600px" mx="auto">
      <VStack spacing={6} align="stretch">
        {/* Header */}
        <HStack justify="space-between" align="center">
          <Text fontSize="2xl" fontWeight="bold">
            My Wallet
          </Text>
          <BiWallet size={32} />
        </HStack>

        {/* Balance Card */}
        <Card.Root variant="elevated" bg="blue.50">
          <Card.Body>
            <VStack align="stretch" spacing={2}>
              <Text fontSize="sm" color="gray.600">
                Current Balance
              </Text>
              <Text fontSize="4xl" fontWeight="bold" color="blue.600">
                {wallet.formattedBalance || `${wallet.currency} ${wallet.balance.toFixed(2)}`}
              </Text>
            </VStack>
          </Card.Body>
        </Card.Root>

        {/* Add Funds Section (Riders Only) */}
        {canAddFunds && (
          <Card.Root>
            <Card.Body>
              <VStack align="stretch" spacing={4}>
                {!showAddFundsForm ? (
                  <Button
                    colorScheme="green"
                    leftIcon={<BiPlus />}
                    onClick={() => setShowAddFundsForm(true)}
                    width="full"
                  >
                    Add Funds
                  </Button>
                ) : (
                  <Box as="form" onSubmit={handleAddFunds}>
                    <VStack spacing={4} align="stretch">
                      <Text fontSize="lg" fontWeight="semibold">
                        Add Funds to Wallet
                      </Text>

                      <VStack spacing={2} align="stretch">
                        <Text fontSize="sm" fontWeight="medium">Amount (required)</Text>
                        <Input
                          type="number"
                          step="0.01"
                          min="0.01"
                          placeholder="Enter amount"
                          value={amount}
                          onChange={(e) => setAmount(e.target.value)}
                          disabled={addingFunds}
                        />
                      </VStack>

                      <HStack spacing={3}>
                        <Button
                          type="submit"
                          colorScheme="green"
                          flex={1}
                          disabled={addingFunds}
                        >
                          {addingFunds ? 'Adding...' : amount && !isNaN(parseFloat(amount)) ? `Add ${wallet.currency} ${parseFloat(amount).toFixed(2)}` : 'Add Funds'}
                        </Button>
                        <Button
                          variant="outline"
                          onClick={() => {
                            setShowAddFundsForm(false);
                            setAmount('');
                          }}
                          disabled={addingFunds}
                        >
                          Cancel
                        </Button>
                      </HStack>
                    </VStack>
                  </Box>
                )}
              </VStack>
            </Card.Body>
          </Card.Root>
        )}
      </VStack>
    </Box>
  );
};

export default WalletPage;