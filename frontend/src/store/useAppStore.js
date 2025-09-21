import {create} from 'zustand';
import {persist} from 'zustand/middleware';
import authService from '../services/authService';
import {API_ENDPOINTS} from '../config/api';

const useAppStore = create(
  persist(
    (set) => ({
      isSidebarOpen: false,
      user: null,
      isAuthenticated: false,
      userRole: null,

      toggleSidebar: () => set((state) => ({ isSidebarOpen: !state.isSidebarOpen })),
      closeSidebar: () => set({ isSidebarOpen: false }),
      openSidebar: () => set({ isSidebarOpen: true }),

      // Login with email and password via backend
      login: async (email, password) => {
        try {
          const result = await authService.login(email, password);

          if (result.success) {
            const user = result.user;
            set({
              user,
              isAuthenticated: true,
              userRole: user.role.toLowerCase()
            });
            return { success: true, user };
          } else {
            return { success: false, error: result.error };
          }
        } catch (error) {
          return { success: false, error: 'Login failed. Please try again.' };
        }
      },

      // Register new user
      register: async (userData) => {
        try {
          return await authService.register(userData);
        } catch (error) {
          return { success: false, error: 'Registration failed. Please try again.' };
        }
      },

      // Initialize authentication on app start
      initializeAuth: async () => {
        try {
          // First check if we have sessionStorage data
          const stored = sessionStorage.getItem('app-store');

          if (!stored) {
            set({
              user: null,
              isAuthenticated: false,
              userRole: null
            });
            return { success: true, authenticated: false };
          }

          const parsed = JSON.parse(stored);

          // Verify session with backend
          const response = await fetch(API_ENDPOINTS.AUTH.STATUS, {
            method: 'GET',
            credentials: 'include', // Include JSESSIONID cookie
            headers: {
              'Content-Type': 'application/json',
            },
          });

          if (response.ok) {
            const result = await response.json();

            if (result.success && result.data && result.data.authenticated) {
              // Session is valid, restore user data from sessionStorage
              if (parsed.state && parsed.state.user) {
                set({
                  user: parsed.state.user,
                  isAuthenticated: true,
                  userRole: parsed.state.user.role.toLowerCase()
                });
                return {
                  success: true,
                  authenticated: true,
                  user: parsed.state.user
                };
              }
            }
          }

          // Session invalid or other error, clear auth state
          set({
            user: null,
            isAuthenticated: false,
            userRole: null
          });
          return { success: true, authenticated: false };
        } catch (error) {
          console.error('Auth initialization error:', error);
          // On any error, clear auth state
          set({
            user: null,
            isAuthenticated: false,
            userRole: null
          });
          return { success: false, authenticated: false };
        }
      },

      setUser: (user) => set({ user, isAuthenticated: !!user, userRole: user?.role?.toLowerCase() || null }),

      logout: async () => {
        try {
          await authService.logout();
        } catch (error) {
          console.error('Logout error:', error);
        } finally {
          // Always clear local state regardless of server response
          set({ user: null, isAuthenticated: false, userRole: null });
        }
      },
    }),
    {
      name: 'app-store',
      storage: {
        getItem: (name) => {
          const value = sessionStorage.getItem(name);
          return value ? JSON.parse(value) : null;
        },
        setItem: (name, value) => {
          sessionStorage.setItem(name, JSON.stringify(value));
        },
        removeItem: (name) => {
          sessionStorage.removeItem(name);
        },
      },
      partialize: (state) => ({
        user: state.user,
        isAuthenticated: state.isAuthenticated,
        userRole: state.userRole,
      }),
    }
  )
);

export default useAppStore;