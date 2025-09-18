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
  DialogFooter,
  DialogCloseTrigger,
  Text,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import useAppStore from '../../store/useAppStore';

const LoginModal = ({ isOpen, onClose }) => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { login } = useAppStore();
  const navigate = useNavigate();
  // TODO: add registration section

  const handleLogin = () => {

    // TODO: replace the login() logic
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

  const handleClose = () => {
    setUsername('');
    setPassword('');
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
          <DialogTitle>Login</DialogTitle>
          Current Dummy users are "driver" and "rider" with no password
          <DialogCloseTrigger />
        </DialogHeader>
        <DialogBody>
          <VStack spacing={4}>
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
              <Input
                type="password"
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                onKeyPress={(e) => e.key === 'Enter' && handleLogin()}
              />
            </Box>
            {error && (
              <Text color="red.500" fontSize="sm">
                {error}
              </Text>
            )}
          </VStack>
        </DialogBody>
        <DialogFooter>
          <HStack spacing={3}>
            <Button variant="outline" onClick={handleClose}>
              Cancel
            </Button>
            <Button onClick={handleLogin}>
              Login
            </Button>
          </HStack>
        </DialogFooter>
      </DialogContent>
    </DialogRoot>
  );
};

export default LoginModal;