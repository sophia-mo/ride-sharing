import React, { useState } from 'react';
import {
  Box,
  Flex,
  IconButton,
  Button,
  Avatar,
  Menu,
  Portal,
  Text, Separator,
} from '@chakra-ui/react';
import { BiMenu, BiLogOut, BiCog, BiSolidUserCircle  } from "react-icons/bi";
import useAppStore from '../../store/useAppStore';
import LoginModal from '../ui/LoginModal';

const TopBar = () => {
  const { toggleSidebar, user, isAuthenticated, userRole, logout } = useAppStore();
  const [isLoginModalOpen, setIsLoginModalOpen] = useState(false);

  const handleLogin = () => {
    setIsLoginModalOpen(true);
  };

  const handleCloseLoginModal = () => {
    setIsLoginModalOpen(false);
  };

  return (
    <Box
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
          <Text>The Ride share, By Gang of Four</Text>
        </Flex>
        
        <Box>
          {isAuthenticated ? (
            <Menu.Root>
              <Menu.Trigger rounded="full" focusRing="outside" >
                  <Avatar.Root>
                    <Avatar.Fallback name="User" />
                  </Avatar.Root>
              </Menu.Trigger>
              <Portal>
                <Menu.Positioner>
                  <Menu.Content>
                    <Menu.Item value="profile">
                      <BiSolidUserCircle />
                      Profile ({userRole})
                    </Menu.Item>
                    <Menu.Item value="settings">
                      <BiCog />
                      Settings
                    </Menu.Item>
                    <Separator />
                    <Menu.Item value="logout" color="fg.error" onClick={logout}>
                      <BiLogOut />
                      Logout
                    </Menu.Item>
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
      <LoginModal
        isOpen={isLoginModalOpen}
        onClose={handleCloseLoginModal}
      />
    </Box>
  );
};

export default TopBar;