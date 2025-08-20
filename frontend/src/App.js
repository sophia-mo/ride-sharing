import React, { useState } from 'react';
import './App.css';
import Homepage from "./pages/Homepage";
import Login from "./pages/Login";
import Profile from "./pages/Profile";
import DriverAvailability from "./pages/DriverAvailability";

function App() {
  // const [currentPage, setCurrentPage] = useState('home');
  // const [isAuthenticated, setIsAuthenticated] = useState(false);
  //
  // const handleLogin = () => {
  //   setIsAuthenticated(true);
  //   setCurrentPage('profile');
  // };
  //
  // const renderPage = () => {
  //   switch(currentPage) {
  //     case 'login':
  //       return <Login onLogin={handleLogin} />;
  //     case 'profile':
  //       return isAuthenticated ? <Profile /> : <Homepage onNavigateToLogin={() => setCurrentPage('login')} />;
  //     default:
  //       return <Homepage onNavigateToLogin={() => setCurrentPage('login')} />;
  //   }
  // };

  return (
    // <div className="App">
    //   {renderPage()}
    // </div>
      <DriverAvailability/>
  );
}

export default App;
