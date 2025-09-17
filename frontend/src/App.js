import React from 'react';
import './App.css';
import { Provider } from "./components/ui/provider";
import Layout from './components/layout/Layout';
import LandingPage from './pages/LandingPage';

function App() {
  return (
    <Provider>
      <Layout>
        <LandingPage />
      </Layout>
    </Provider>
  );
}

export default App;
