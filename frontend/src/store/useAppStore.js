import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import authService from '../services/authService';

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
          const result = await authService.register(userData);
          return result;
        } catch (error) {
          return { success: false, error: 'Registration failed. Please try again.' };
        }
      },

      // Initialize authentication on app start
      initializeAuth: async () => {
        try {
          const result = await authService.initializeAuth();

          if (result.authenticated && result.user) {
            set({
              user: result.user,
              isAuthenticated: true,
              userRole: result.user.role.toLowerCase()
            });
          } else {
            set({
              user: null,
              isAuthenticated: false,
              userRole: null
            });
          }

          return result;
        } catch (error) {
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