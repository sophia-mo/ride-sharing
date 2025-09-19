import React from 'react';
import './App.css';
import { Provider } from "./components/ui/provider";
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/layout/Layout';
import LandingPage from './pages/LandingPage';
import DriverHomePage from './pages/DriverHomePage';
import RiderHomePage from './pages/RiderHomePage';
import RiderRequestRidePage from './pages/RiderRequestRidePage';
import DriverAvailabilityPage from './pages/DriverAvailabilityPage';
import DriverAvailability from './components/DriverAvailability';
import DriverViewRidesPage from './pages/DriverViewRidesPage';
import RideAcceptedPage from './pages/RideAcceptedPage';
import useAppStore from './store/useAppStore';

function App() {
  const { isAuthenticated, userRole } = useAppStore();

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
              path="/driver/ride-accepted"
              element={
                isAuthenticated && userRole === 'driver' ? (
                  <RideAcceptedPage />
                ) : (
                  <Navigate to="/" replace />
                )
              }
            />
            {/*<Route*/}
            {/*  path="/driver/debug-availability"*/}
            {/*  element={*/}
            {/*    isAuthenticated && userRole === 'driver' ? (*/}
            {/*      <DriverAvailability />*/}
            {/*    ) : (*/}
            {/*      <Navigate to="/" replace />*/}
            {/*    )*/}
            {/*  }*/}
            {/*/>*/}
          </Routes>
        </Layout>
      </Router>
    </Provider>
  );
}

export default App;
