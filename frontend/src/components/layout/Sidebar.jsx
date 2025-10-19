import React from 'react';
import {
  Box,
  VStack,
  Text,
  Button,
  Separator,
  Drawer,
  CloseButton,
  Portal,
  useBreakpointValue,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import useAppStore from '../../store/useAppStore';

const Sidebar = () => {
  const { isSidebarOpen, closeSidebar, isAuthenticated, userRole } = useAppStore();
  const isMobile = useBreakpointValue({ base: true, md: false });
  const navigate = useNavigate();

  const getNavigationItems = () => {
    if (!isAuthenticated) {
      return [
        { label: 'Landing', path: '/' }
      ];
    }

    if (userRole === 'driver') {
      return [
        { label: 'Dashboard', path: '/driver' },
        { label: 'Availability', path: '/driver/availability' },
        { label: 'Rides', path: '/driver/rides' },
        { label: 'Ride History', path: '/driver/completed-rides' },
        { label: 'Wallet', path: '/wallet' },
        // { label: 'Debug Availability', path: '/driver/debug-availability' }
      ];
    }

    if (userRole === 'rider') {
      return [
        { label: 'Dashboard', path: '/rider' },
        { label: 'Request Ride', path: '/rider/request' },
        { label: 'Ride History', path: '/rider/ride-history' },
        { label: 'Wallet', path: '/wallet' }
      ];
    }

    return [];
  };

  const handleNavigation = (path) => {
    navigate(path);
    if (isMobile) {
      closeSidebar();
    }
  };

  const navigationItems = getNavigationItems();

  const sidebarContent = (
    <VStack spacing={2} align="stretch">
      <Text fontSize="lg" fontWeight="bold" mb={4}>
        Navigation
      </Text>
      <Separator />
      {navigationItems.map((item) => (
        <Button
          key={item.path}
          variant="ghost"
          justifyContent="flex-start"
          onClick={() => handleNavigation(item.path)}
        >
          {item.label}
        </Button>
      ))}
    </VStack>
  );

  if (isMobile) {
    return (
      <Drawer.Root open={isSidebarOpen} onOpenChange={({ open }) => !open && closeSidebar()}>
        <Portal>
          <Drawer.Backdrop />
          <Drawer.Positioner>
            <Drawer.Content>
              <Drawer.Header>
                <Drawer.Title>Menu</Drawer.Title>
                <CloseButton onClick={closeSidebar} />
              </Drawer.Header>
              <Drawer.Body>
                {sidebarContent}
              </Drawer.Body>
            </Drawer.Content>
          </Drawer.Positioner>
        </Portal>
      </Drawer.Root>
    );
  }

  return (
    <Box
      w={isSidebarOpen ? "250px" : "0"}
      borderRight="1px"
      overflow="hidden"
      h="calc(100vh - 60px)"
      position="fixed"
      left={0}
      top="60px"
      zIndex={50}
    >
      <Box p={4} h="full" overflowY="auto">
        {sidebarContent}
      </Box>
    </Box>
  );
};

export default Sidebar;