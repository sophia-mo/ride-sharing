import React, { useState } from 'react';
import {
  Box,
  Button,
  Input,
  VStack,
  HStack,
  DialogRoot,
  DialogBackdrop,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogBody,
  DialogCloseTrigger,
  Text,
  Tabs,
  RadioCard,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import useAppStore from '../../store/useAppStore';
import { PasswordInput } from './PasswordInput';

const LoginModal = ({ isOpen, onClose }) => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [role, setRole] = useState('rider');
  const [error, setError] = useState('');
  const { login } = useAppStore();
  const navigate = useNavigate();

  const handleLogin = () => {

    // TODO: replace the login() logic in src/store/useAppStore.js
    const result = login(username);

    if (result.success) {
      onClose();
      setError('');
      // Navigate to appropriate page based on user role
      if (result.user.role === 'driver') {
        navigate('/driver');
      } else if (result.user.role === 'rider') {
        navigate('/rider');
      }
    } else {
      setError('Please enter "driver" or "rider" as username');
    }
  };

  const handleRegister = () => {
    setError('');

    if (!name || !email || !password) {
      setError('Please fill in all fields');
      return;
    }

    setError('Email already exists. Please use a different email.');
  }; // TODO: replace the register logic

  const handleClose = () => {
    setUsername('');
    setPassword('');
    setName('');
    setEmail('');
    setRole('rider');
    setError('');
    onClose();
  };

  return (
    <DialogRoot open={isOpen} onOpenChange={handleClose}>
      <DialogBackdrop
        position="fixed"
        top={0}
        left={0}
        width="100vw"
        height="100vh"
        backgroundColor="rgba(0, 0, 0, 0.5)"
        zIndex={1000}
      />
      <DialogContent
        position="fixed"
        top="35%"
        left="50%"
        transform="translate(-50%, -50%)"
        zIndex={1001}
        maxWidth="400px"
        width="90vw"
      >
        <DialogHeader>
          <DialogTitle>Authentication</DialogTitle>
          <DialogCloseTrigger />
        </DialogHeader>
        <DialogBody>
          <Tabs.Root defaultValue="login">
            <Tabs.List>
              <Tabs.Trigger value="login">Login</Tabs.Trigger>
              <Tabs.Trigger value="signup">Sign Up</Tabs.Trigger>
            </Tabs.List>

            <Tabs.Content value="login">
              <VStack spacing={4} mt={4}>
                <Box width="100%">
                  <Text mb={2}>Username</Text>
                  <Input
                    placeholder="Enter your username"
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Password</Text>
                  <PasswordInput
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    onKeyPress={(e) => e.key === 'Enter' && handleLogin()}
                  />
                </Box>
                <Text fontSize="sm" color="gray.500">
                  Current Dummy users are "driver" and "rider" with no password
                </Text>
                <Button onClick={handleLogin} width="100%">
                  Login
                </Button>
              </VStack>
            </Tabs.Content>

            <Tabs.Content value="signup">
              <VStack spacing={4} mt={4}>
                <Box width="100%">
                  <Text mb={2}>Name</Text>
                  <Input
                    placeholder="Enter your full name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Email</Text>
                  <Input
                    type="email"
                    placeholder="Enter your email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Password</Text>
                  <PasswordInput
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                  />
                </Box>
                <Box width="100%">
                  <RadioCard.Root value={role} onValueChange={(e) => setRole(e.value)}>
                    <RadioCard.Label>Role</RadioCard.Label>
                    <HStack align="stretch">
                      <RadioCard.Item value="rider">
                        <RadioCard.ItemHiddenInput />
                        <RadioCard.ItemControl>
                          <RadioCard.ItemText>Rider</RadioCard.ItemText>
                          <RadioCard.ItemIndicator />
                        </RadioCard.ItemControl>
                      </RadioCard.Item>
                      <RadioCard.Item value="driver">
                        <RadioCard.ItemHiddenInput />
                        <RadioCard.ItemControl>
                          <RadioCard.ItemText>Driver</RadioCard.ItemText>
                          <RadioCard.ItemIndicator />
                        </RadioCard.ItemControl>
                      </RadioCard.Item>
                    </HStack>
                  </RadioCard.Root>
                </Box>
                <Button mt="10pt" onClick={handleRegister} width="100%">
                  Sign Up
                </Button>
              </VStack>
            </Tabs.Content>
          </Tabs.Root>

          {error && (
            <Text color="red.500" fontSize="sm" mt={4}>
              {error}
            </Text>
          )}
        </DialogBody>
      </DialogContent>
    </DialogRoot>
  );
};

export default LoginModal;