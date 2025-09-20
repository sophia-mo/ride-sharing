/**
 * Test authentication service for Gang of Four application
 * Uses simplified test endpoints to demonstrate frontend-backend connectivity
 */

const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080';

class TestAuthService {
  /**
   * Test server connectivity
   */
  async ping() {
    try {
      const response = await fetch(`${API_BASE_URL}/api/test/ping`, {
        method: 'GET',
        credentials: 'include'
      });

      const result = await response.json();
      return {
        success: result.success,
        data: result.data,
        message: result.message || 'Ping successful'
      };
    } catch (error) {
      console.error('Ping error:', error);
      return {
        success: false,
        error: 'Network error. Backend server may not be running.'
      };
    }
  }

  /**
   * Login user with test credentials
   */
  async login(email, password) {
    try {
      const response = await fetch(`${API_BASE_URL}/api/test/login`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        credentials: 'include',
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
   * Register new user with test service
   */
  async register(userData) {
    try {
      const { name, email, password, role } = userData;

      const response = await fetch(`${API_BASE_URL}/api/test/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
        },
        credentials: 'include',
        body: new URLSearchParams({
          name: name,
          email: email,
          password: password,
          role: role.toUpperCase()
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
   * Mock logout (no session management in test mode)
   */
  async logout() {
    return {
      success: true,
      message: 'Logged out successfully (test mode)'
    };
  }

  /**
   * Mock current user (no session management in test mode)
   */
  async getCurrentUser() {
    return {
      success: false,
      error: 'Not authenticated (test mode)'
    };
  }

  /**
   * Mock auth status
   */
  async checkAuthStatus() {
    return {
      success: true,
      authenticated: false
    };
  }

  /**
   * Mock initialization
   */
  async initializeAuth() {
    return {
      success: true,
      authenticated: false,
      user: null
    };
  }
}

// Create and export a singleton instance
const testAuthService = new TestAuthService();
export default testAuthService;