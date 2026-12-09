import { createRouter, createWebHistory } from 'vue-router'

export const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('../views/HomeView.vue'),
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../views/RegisterView.vue'),
    },
    {
      path: '/dashboard',
      name: 'dashboard',
      component: () => import('../views/DashboardView.vue'),
    },
    {
      path: '/create',
      name: 'create-wall',
      component: () => import('../views/CreateWallView.vue'),
    },
    {
      path: '/wall/:wallId',
      name: 'manage-wall',
      component: () => import('../views/ManageWallView.vue'),
    },
    {
      path: '/wall/:wallId/gift',
      name: 'unlock-experience',
      component: () => import('../views/UnlockExperienceView.vue'),
    },
    {
      path: '/wall/:wallId/theme',
      name: 'theme-editor',
      component: () => import('../views/ThemeEditorView.vue'),
    },
    {
      path: '/tree/:shareCode',
      name: 'public-tree',
      component: () => import('../views/PublicTreeView.vue'),
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('../views/AdminView.vue'),
    },
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('../views/NotFoundView.vue'),
    },
  ],
  scrollBehavior: () => ({ top: 0 }),
})
