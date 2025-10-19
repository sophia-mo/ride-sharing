/**
 * API configuration for Gang of Four application
 * Centralized API URL management
 */

const getApiBaseUrl = () => {
    const environment = process.env.REACT_APP_ENVIRONMENT || process.env.NODE_ENV;
    if (environment === 'development') {
        return "http://localhost:8080/api";
    }
    return "https://gof-api.onrender.com/api";
};

export const API_BASE_URL = getApiBaseUrl();

// Specific API endpoints
export const API_ENDPOINTS = {
    // Authentication endpoints
    AUTH: {
        LOGIN: `${API_BASE_URL}/auth/login`,
        REGISTER: `${API_BASE_URL}/auth/register`,
        LOGOUT: `${API_BASE_URL}/auth/logout`,
        USER: `${API_BASE_URL}/auth/user`,
        STATUS: `${API_BASE_URL}/auth/status`
    },

    // Driver endpoints
    DRIVER: {
        AVAILABILITY: `${API_BASE_URL}/driver-availability`,
        DRIVERS: `${API_BASE_URL}/drivers`
    },

    // Rider endpoints
    RIDER: {
        RIDERS: `${API_BASE_URL}/riders`,
        RIDES: `${API_BASE_URL}/rides`
    },

    // Rides endpoints (for ride management)
    RIDES: {
        BASE: `${API_BASE_URL}/rides`,
        HISTORY: (riderId) => `${API_BASE_URL}/rides?action=history&riderId=${riderId}`,
        DRIVER_HISTORY: (driverId) => `${API_BASE_URL}/rides?action=driver-history&driverId=${driverId}`,
        FARE_ESTIMATE: (pickup, destination) => `${API_BASE_URL}/rides?action=fare-estimate&pickup=${pickup}&destination=${destination}`,
        REQUEST: `${API_BASE_URL}/rides?action=request`,
        AVAILABLE: (driverId) => `${API_BASE_URL}/rides?action=available&driverId=${driverId}`,
        ACCEPT: `${API_BASE_URL}/rides?action=accept`,
        UPDATE_STATUS: `${API_BASE_URL}/rides?action=update-status`,
        COMPLETE: `${API_BASE_URL}/rides?action=complete`,
        CANCEL: `${API_BASE_URL}/rides?action=cancel`
    }
};

export default API_BASE_URL;