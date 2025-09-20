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
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [name, setName] = useState('');
  const [registerEmail, setRegisterEmail] = useState('');
  const [registerPassword, setRegisterPassword] = useState('');
  const [role, setRole] = useState('rider');
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const { login, register } = useAppStore();
  const navigate = useNavigate();

  const handleLogin = async () => {
    if (!email || !password) {
      setError('Please enter both email and password');
      return;
    }

    setIsLoading(true);
    setError('');

    try {
      const result = await login(email.trim(), password);

      if (result.success) {
        onClose();
        setError('');
        // Navigate to appropriate page based on user role
        if (result.user.role.toLowerCase() === 'driver') {
          navigate('/driver');
        } else if (result.user.role.toLowerCase() === 'rider') {
          navigate('/rider');
        } else {
          navigate('/dashboard'); // Default for admin or other roles
        }
      } else {
        setError(result.error || 'Login failed. Please check your credentials.');
      }
    } catch (error) {
      setError('Login failed. Please check your connection and try again.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleRegister = async () => {
    if (!name || !registerEmail || !registerPassword) {
      setError('Please fill in all fields');
      return;
    }

    setIsLoading(true);
    setError('');

    try {
      const userData = {
        name: name.trim(),
        email: registerEmail.trim(),
        password: registerPassword,
        role: role
      };

      const result = await register(userData);

      if (result.success) {
        setError('');
        // Show success message and switch to login tab
        setError('Registration successful! Please log in with your credentials.');
        // Clear registration form
        setName('');
        setRegisterEmail('');
        setRegisterPassword('');
        setRole('rider');

        // Optionally switch to login tab after a delay
        setTimeout(() => {
          setError('');
        }, 3000);
      } else {
        setError(result.error || 'Registration failed. Please try again.');
      }
    } catch (error) {
      setError('Registration failed. Please check your connection and try again.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleClose = () => {
    setEmail('');
    setPassword('');
    setName('');
    setRegisterEmail('');
    setRegisterPassword('');
    setRole('rider');
    setError('');
    setIsLoading(false);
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
                  <Text mb={2}>Email</Text>
                  <Input
                    type="email"
                    placeholder="Enter your email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    disabled={isLoading}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Password</Text>
                  <PasswordInput
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    onKeyPress={(e) => e.key === 'Enter' && !isLoading && handleLogin()}
                    disabled={isLoading}
                  />
                </Box>
                <Text fontSize="sm" color="gray.500">
                  Test users: admin@test.com, rider@test.com, driver@test.com (password: admin123, rider123, driver123)
                </Text>
                <Button
                  onClick={handleLogin}
                  width="100%"
                  disabled={isLoading}
                  loading={isLoading}
                >
                  {isLoading ? 'Logging in...' : 'Login'}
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
                    disabled={isLoading}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Email</Text>
                  <Input
                    type="email"
                    placeholder="Enter your email"
                    value={registerEmail}
                    onChange={(e) => setRegisterEmail(e.target.value)}
                    disabled={isLoading}
                  />
                </Box>
                <Box width="100%">
                  <Text mb={2}>Password</Text>
                  <PasswordInput
                    placeholder="Enter your password"
                    value={registerPassword}
                    onChange={(e) => setRegisterPassword(e.target.value)}
                    disabled={isLoading}
                  />
                </Box>
                <Box width="100%">
                  <RadioCard.Root value={role} onValueChange={(e) => setRole(e.value)} disabled={isLoading}>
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
                <Button
                  mt="10pt"
                  onClick={handleRegister}
                  width="100%"
                  disabled={isLoading}
                  loading={isLoading}
                >
                  {isLoading ? 'Signing up...' : 'Sign Up'}
                </Button>
              </VStack>
            </Tabs.Content>
          </Tabs.Root>

          {error && (
            <Text
              color={error.includes('successful') ? 'green.500' : 'red.500'}
              fontSize="sm"
              mt={4}
            >
              {error}
            </Text>
          )}
        </DialogBody>
      </DialogContent>
    </DialogRoot>
  );
};

export default LoginModal;