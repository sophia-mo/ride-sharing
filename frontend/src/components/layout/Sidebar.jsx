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
import useAppStore from '../../store/useAppStore';

const Sidebar = () => {
  const { isSidebarOpen, closeSidebar, isAuthenticated } = useAppStore();
  const isMobile = useBreakpointValue({ base: true, md: false });

  const navigationItems = [
    { label: 'Landing', path: '/' },
    { label: 'Login', path: '/login', showWhenNotAuth: true },
    { label: 'Driver Home', path: '/driver/home', requiresAuth: true },
    { label: 'Driver Rides', path: '/driver/rides', requiresAuth: true },
    { label: 'Driver Availability', path: '/driver/availability', requiresAuth: true },
    { label: 'Rider Home', path: '/rider/home', requiresAuth: true },
  ];

  const handleNavigation = (path) => {
    console.log(`Navigate to: ${path}`);
    if (isMobile) {
      closeSidebar();
    }
  };

  const filteredItems = navigationItems.filter(item => {
    if (item.requiresAuth && !isAuthenticated) return false;
    return !(item.showWhenNotAuth && isAuthenticated);

  });

  const sidebarContent = (
    <VStack spacing={2} align="stretch">
      <Text fontSize="lg" fontWeight="bold" mb={4}>
        Navigation
      </Text>
      <Separator />
      {filteredItems.map((item) => (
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
      transition="width 0.3s ease"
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