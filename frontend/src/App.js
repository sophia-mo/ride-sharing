import React, { useEffect, useState } from 'react';
import './App.css';
import { Provider } from "./components/ui/provider";
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/layout/Layout';
import LandingPage from './pages/LandingPage';
import DriverHomePage from './pages/DriverHomePage';
import RiderHomePage from './pages/RiderHomePage';
import RiderRequestRidePage from './pages/RiderRequestRidePage';
import DriverAvailabilityPage from './pages/DriverAvailabilityPage';
import DriverViewRidesPage from './pages/DriverViewRidesPage';
import DriverCompletedRidesPage from './pages/DriverCompletedRidesPage';
import RideAcceptedPage from './pages/RideAcceptedPage';
import WalletPage from './pages/WalletPage';
import useAppStore from './store/useAppStore';

function App() {
  const { isAuthenticated, userRole, initializeAuth } = useAppStore();
  const [isInitializing, setIsInitializing] = useState(true);

  // Initialize authentication on app start
  useEffect(() => {
    const initAuth = async () => {
      try {
        await initializeAuth();
      } catch (error) {
        console.error('Failed to initialize authentication:', error);
      } finally {
        setIsInitializing(false);
      }
    };

    initAuth();
  }, [initializeAuth]);

  // Show loading state while initializing
  if (isInitializing) {
    return (
      <Provider>
        <div style={{
          display: 'flex',
          justifyContent: 'center',
          alignItems: 'center',
          height: '100vh',
          fontSize: '18px'
        }}>
          Loading...
        </div>
      </Provider>
    );
  }

  return (
    <Provider>
      <Router>
        <Layout>
          <Routes>
            <Route
              path="/"
              element={
                !isAuthenticated ? (
                  <LandingPage />
                ) : userRole === 'driver' ? (
                  <Navigate to="/driver" replace />
                ) : (
                  <Navigate to="/rider" replace />
                )
              }
            />
            <Route
              path="/driver"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <DriverHomePage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/rider"
              element={
                isAuthenticated && userRole === 'rider' ? (
                  <RiderHomePage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/driver/availability"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <DriverAvailabilityPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/driver/rides"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <DriverViewRidesPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/driver/completed-rides"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <DriverCompletedRidesPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/rider/request"
              element={
                isAuthenticated && userRole === 'rider' ? (
                  <RiderRequestRidePage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/rider/ride-history"
              element={
                isAuthenticated && userRole === 'rider' ? (
                  <DriverCompletedRidesPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/driver/ride-accepted"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <RideAcceptedPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            <Route
              path="/wallet"
              element={
                isAuthenticated ? (
                  <WalletPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
          </Routes>
        </Layout>
      </Router>
    </Provider>
  );
}

export default App;
