/**
 * Authentication service for Gang of Four application
 * Handles communication with the Spring Security backend
 */

// Environment-based API URL configuration
const getApiBaseUrl = () => {
    const environment = process.env.REACT_APP_ENVIRONMENT || process.env.NODE_ENV;
    if (environment === 'development') {
        return "http://localhost:8080/api";
    }
    return "https://gof-api.onrender.com/api";
};

const API_BASE_URL = getApiBaseUrl();

class AuthService {
  /**
   * Login user with email and password
   * @param {string} email - User email
   * @param {string} password - User password
   * @returns {Promise<Object>} Login response
   */
  async login(email, password) {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        credentials: 'include', // Include cookies for session management
        body: new URLSearchParams({
          email: email,
          password: password
        })
      });

      const result = await response.json();

      if (result.success) {
        return {
          success: true,
          user: result.data,
          message: result.message
        };
      } else {
        return {
          success: false,
          error: result.error || 'Login failed'
        };
      }
    } catch (error) {
      console.error('Login error:', error);
      return {
        success: false,
        error: 'Network error. Please check your connection.'
      };
    }
  }

  /**
   * Register new user
   * @param {Object} userData - User registration data
   * @returns {Promise<Object>} Registration response
   */
  async register(userData) {
    try {
      const { name, email, password, role } = userData;

      const response = await fetch(`${API_BASE_URL}/api/auth/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        credentials: 'include',
        body: new URLSearchParams({
          name: name,
          email: email,
          password: password,
          role: role.toUpperCase() // Backend expects uppercase roles
        })
      });

      const result = await response.json();

      if (result.success) {
        return {
          success: true,
          user: result.data,
          message: result.message
        };
      } else {
        return {
          success: false,
          error: result.error || 'Registration failed'
        };
      }
    } catch (error) {
      console.error('Registration error:', error);
      return {
        success: false,
        error: 'Network error. Please check your connection.'
      };
    }
  }

  /**
   * Logout user
   * @returns {Promise<Object>} Logout response
   */
  async logout() {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/logout`, {
        method: 'POST',
        credentials: 'include'
      });

      const result = await response.json();
      return {
        success: result.success || true,
        message: result.message || 'Logged out successfully'
      };
    } catch (error) {
      console.error('Logout error:', error);
      // Even if logout fails on server, we can still clear local state
      return {
        success: true,
        message: 'Logged out locally'
      };
    }
  }

  /**
   * Get current authenticated user
   * @returns {Promise<Object>} Current user response
   */
  async getCurrentUser() {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/user`, {
        method: 'GET',
        credentials: 'include'
      });

      const result = await response.json();

      if (result.success) {
        return {
          success: true,
          user: result.data
        };
      } else {
        return {
          success: false,
          error: result.error || 'Not authenticated'
        };
      }
    } catch (error) {
      console.error('Get current user error:', error);
      return {
        success: false,
        error: 'Network error'
      };
    }
  }

  /**
   * Check authentication status
   * @returns {Promise<Object>} Authentication status
   */
  async checkAuthStatus() {
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/status`, {
        method: 'GET',
        credentials: 'include'
      });

      const result = await response.json();

      if (result.success) {
        return {
          success: true,
          authenticated: result.data.authenticated
        };
      } else {
        return {
          success: false,
          authenticated: false
        };
      }
    } catch (error) {
      console.error('Check auth status error:', error);
      return {
        success: false,
        authenticated: false
      };
    }
  }

  /**
   * Initialize authentication on app start
   * Checks if user is already authenticated and loads user data
   * @returns {Promise<Object>} Initialization result
   */
  async initializeAuth() {
    try {
      const statusResult = await this.checkAuthStatus();

      if (statusResult.authenticated) {
        const userResult = await this.getCurrentUser();

        if (userResult.success) {
          return {
            success: true,
            authenticated: true,
            user: userResult.user
          };
        }
      }

      return {
        success: true,
        authenticated: false,
        user: null
      };
    } catch (error) {
      console.error('Initialize auth error:', error);
      return {
        success: false,
        authenticated: false,
        user: null
      };
    }
  }
}

// Create and export a singleton instance
const authService = new AuthService();
export default authService;