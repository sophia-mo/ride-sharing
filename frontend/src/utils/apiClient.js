/**
 * API client utility for making authenticated requests with JWT tokens
 */

/**
 * Make an authenticated API request with JWT token
 * @param {string} url - The API endpoint URL
 * @param {Object} options - Fetch options (method, body, etc.)
 * @returns {Promise<Response>} The fetch response
 */
export const authenticatedFetch = async (url, options = {}) => {
  const token = localStorage.getItem('jwt_token');

  const headers = {
    'Content-Type': 'application/json',
    ...options.headers
  };

  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  return fetch(url, {
    ...options,
    headers
  });
};

/**
 * Make an authenticated API request and parse JSON response
 * @param {string} url - The API endpoint URL
 * @param {Object} options - Fetch options (method, body, etc.)
 * @returns {Promise<Object>} The parsed JSON response
 */
export const authenticatedFetchJson = async (url, options = {}) => {
  const response = await authenticatedFetch(url, options);
  return response.json();
};