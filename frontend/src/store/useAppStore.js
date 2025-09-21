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
          // Check if we have JWT token in localStorage
          const token = localStorage.getItem('jwt_token');

          if (!token) {
            set({
              user: null,
              isAuthenticated: false,
              userRole: null
            });
            return { success: true, authenticated: false };
          }

          // Verify token with backend using authService
          const statusResult = await authService.checkAuthStatus();

          if (statusResult.authenticated) {
            // Token is valid, get user data
            const userResult = await authService.getCurrentUser();

            if (userResult.success && userResult.user) {
              set({
                user: userResult.user,
                isAuthenticated: true,
                userRole: userResult.user.role.toLowerCase()
              });
              return {
                success: true,
                authenticated: true,
                user: userResult.user
              };
            }
          }

          // Token invalid or other error, clear auth state
          localStorage.removeItem('jwt_token');
          set({
            user: null,
            isAuthenticated: false,
            userRole: null
          });
          return { success: true, authenticated: false };
        } catch (error) {
          console.error('Auth initialization error:', error);
          // On any error, clear auth state
          localStorage.removeItem('jwt_token');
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
          const value = localStorage.getItem(name);
          return value ? JSON.parse(value) : null;
        },
        setItem: (name, value) => {
          localStorage.setItem(name, JSON.stringify(value));
        },
        removeItem: (name) => {
          localStorage.removeItem(name);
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