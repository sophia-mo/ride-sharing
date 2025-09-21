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
        console.log('🔄 initializeAuth: Starting authentication check...');

        try {
          // First check if we have sessionStorage data
          const stored = sessionStorage.getItem('app-store');
          console.log('💾 initializeAuth: Stored data exists:', !!stored);

          if (!stored) {
            console.log('❌ initializeAuth: No stored auth data found');
            set({
              user: null,
              isAuthenticated: false,
              userRole: null
            });
            return { success: true, authenticated: false };
          }

          const parsed = JSON.parse(stored);
          console.log('📋 initializeAuth: Parsed stored data:', {
            hasState: !!parsed.state,
            hasUser: !!parsed.state?.user,
            userEmail: parsed.state?.user?.email
          });

          // Verify session with backend
          console.log('🌐 initializeAuth: Checking backend session status...');
          const response = await fetch(API_ENDPOINTS.AUTH.STATUS, {
            method: 'GET',
            credentials: 'include', // Include JSESSIONID cookie
            headers: {
              'Content-Type': 'application/json',
            },
          });

          console.log('📡 initializeAuth: Backend response:', {
            ok: response.ok,
            status: response.status,
            statusText: response.statusText
          });

          if (response.ok) {
            const result = await response.json();
            console.log('📊 initializeAuth: Backend result:', result);
            console.log('🔍 initializeAuth: Backend data details:', result.data);

            if (result.success && result.data && result.data.authenticated) {
              // Session is valid, restore user data from sessionStorage
              if (parsed.state && parsed.state.user) {
                console.log('✅ initializeAuth: Session valid, restoring user');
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
              } else {
                console.log('⚠️ initializeAuth: Session valid but no user data in storage');
              }
            } else {
              console.log('❌ initializeAuth: Backend says not authenticated');
            }
          } else {
            console.log('❌ initializeAuth: Backend request failed');
          }

          // Session invalid or other error, clear auth state
          console.log('🧹 initializeAuth: Clearing auth state');
          set({
            user: null,
            isAuthenticated: false,
            userRole: null
          });
          return { success: true, authenticated: false };
        } catch (error) {
          console.error('💥 initializeAuth: Error occurred:', error);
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