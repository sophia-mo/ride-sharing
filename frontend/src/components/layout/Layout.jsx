import React from 'react';
import { Box, Flex } from '@chakra-ui/react';
import TopBar from './TopBar';
import Sidebar from './Sidebar';
import useAppStore from '../../store/useAppStore';

const Layout = ({ children }) => {
  const { isSidebarOpen } = useAppStore();

  return (
    <Box h="100vh" overflow="hidden">
      <TopBar />
      <Flex h="calc(100vh - 60px)">
        <Sidebar />
        <Box
          flex={1}
          ml={isSidebarOpen ? { base: 0, md: "250px" } : 0}
          transition="margin-left 0.3s ease"
          overflow="auto"
          p={4}
        >
          {children}
        </Box>
      </Flex>
    </Box>
  );
};

export default Layout;