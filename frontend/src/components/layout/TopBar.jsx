import React from 'react';
import {
  Box,
  Flex,
  IconButton,
  Button,
  Avatar,
  Menu,
  Portal,
} from '@chakra-ui/react';
import { BiMenu } from "react-icons/bi";
import useAppStore from '../../store/useAppStore';

const TopBar = () => {
  const { toggleSidebar, user, isAuthenticated } = useAppStore();

  const handleLogin = () => {
    console.log('Navigate to login');
  };

  return (
    <Box 
      // bg="white"
      // borderBottom="1px"
      // borderColor="gray.200"
      px={4} 
      py={2}
      position="sticky"
      top={0}
      zIndex={100}
    >
      <Flex justify="space-between" align="center">
        <Flex align="center" gap={4}>
          <IconButton
            children={<BiMenu />}
            variant="ghost"
            onClick={toggleSidebar}
            aria-label="Toggle sidebar"
          />
          <text>The Ride share, By Gang of Four</text>
        </Flex>
        
        <Box>
          {isAuthenticated ? (
            <Menu.Root>
              <Menu.Trigger asChild>
                <Avatar 
                  size="sm" 
                  name={user?.name || 'User'} 
                  cursor="pointer"
                />
              </Menu.Trigger>
              <Portal>
                <Menu.Positioner>
                  <Menu.Content>
                    <Menu.Item value="profile">Profile</Menu.Item>
                    <Menu.Item value="settings">Settings</Menu.Item>
                    <Menu.Item value="logout">Logout</Menu.Item>
                  </Menu.Content>
                </Menu.Positioner>
              </Portal>
            </Menu.Root>
          ) : (
            <Button 
              colorScheme="blue" 
              size="sm"
              onClick={handleLogin}
            >
              Login
            </Button>
          )}
        </Box>
      </Flex>
    </Box>
  );
};

export default TopBar;