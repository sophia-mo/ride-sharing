import React from 'react';
import './App.css';
import DriverAvailability from "./components/DriverAvailability";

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
