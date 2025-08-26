import React from 'react';
import './App.css';
import DriverAvailability from "./components/DriverAvailability";
import {Provider} from "./components/ui/provider";

function App() {

  return (
    <Provider>
      <DriverAvailability/>
    </Provider>
  );
}

export default App;
