/**
 * Authentication service for Gang of Four application
 * Handles communication with the Spring Security backend
 */

import { API_ENDPOINTS } from '../config/api';

class AuthService {
  /**
   * Login user with email and password
   * @param {string} email - User email
   * @param {string} password - User password
   * @returns {Promise<Object>} Login response
   */
  async login(email, password) {
    try {
      const response = await fetch(API_ENDPOINTS.AUTH.LOGIN, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: new URLSearchParams({
          email: email,
          password: password
        })
      });

      const result = await response.json();

      if (result.success && result.token) {
        // Store JWT token in localStorage
        localStorage.setItem('jwt_token', result.token);

        return {
          success: true,
          user: result.data,
          token: result.token,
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

      const response = await fetch(API_ENDPOINTS.AUTH.REGISTER, {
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
      const token = localStorage.getItem('jwt_token');

      const response = await fetch(API_ENDPOINTS.AUTH.LOGOUT, {
        method: 'POST',
        headers: {
          'Authorization': token ? `Bearer ${token}` : '',
          'Content-Type': 'application/json'
        }
      });

      const result = await response.json();

      // Always remove JWT token from localStorage
      localStorage.removeItem('jwt_token');

      return {
        success: result.success || true,
        message: result.message || 'Logged out successfully'
      };
    } catch (error) {
      console.error('Logout error:', error);
      // Even if logout fails on server, we can still clear local state
      localStorage.removeItem('jwt_token');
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
      const token = localStorage.getItem('jwt_token');

      if (!token) {
        return {
          success: false,
          error: 'No authentication token found'
        };
      }

      const response = await fetch(API_ENDPOINTS.AUTH.USER, {
        method: 'GET',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json'
        }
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
      const token = localStorage.getItem('jwt_token');

      if (!token) {
        return {
          success: true,
          authenticated: false
        };
      }

      const response = await fetch(API_ENDPOINTS.AUTH.STATUS, {
        method: 'GET',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json'
        }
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