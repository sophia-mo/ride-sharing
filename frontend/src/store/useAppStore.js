import { create } from 'zustand';
import { persist } from 'zustand/middleware';

const DUMMY_USERS = {
  driver: { id: 1, username: 'driver', role: 'driver', name: 'Driver User' },
  rider: { id: 2, username: 'rider', role: 'rider', name: 'Rider User' }
};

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

      // TODO: replace the login logic here, update the local user variables
      login: (username) => {
        const user = DUMMY_USERS[username];
        if (user) {
          set({
            user,
            isAuthenticated: true,
            userRole: user.role
          });
          return { success: true, user };
        }
        return { success: false, error: 'Invalid username' };
      },

      setUser: (user) => set({ user, isAuthenticated: !!user, userRole: user?.role || null }),
      logout: () => set({ user: null, isAuthenticated: false, userRole: null }),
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