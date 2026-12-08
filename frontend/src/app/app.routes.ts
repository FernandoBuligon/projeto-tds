import { Routes } from '@angular/router';
import { administradorGuard, autenticadoGuard, visitanteGuard } from './core/guards';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Entrar | BoraFazer',
    canActivate: [visitanteGuard],
    loadComponent: () => import('./pages/login').then((m) => m.Login),
  },
  {
    path: 'cadastro',
    title: 'Criar conta | BoraFazer',
    canActivate: [visitanteGuard],
    loadComponent: () => import('./pages/cadastro').then((m) => m.Cadastro),
  },
  {
    path: '',
    canActivate: [autenticadoGuard],
    loadComponent: () => import('./pages/layout').then((m) => m.Layout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'tarefas' },
      {
        path: 'tarefas',
        title: 'Tarefas | BoraFazer',
        loadComponent: () => import('./pages/tarefas/tarefas').then((m) => m.Tarefas),
      },
      {
        path: 'categorias',
        title: 'Categorias | BoraFazer',
        loadComponent: () => import('./pages/categorias').then((m) => m.Categorias),
      },
      {
        path: 'perfil',
        title: 'Meu perfil | BoraFazer',
        loadComponent: () => import('./pages/perfil').then((m) => m.Perfil),
      },
      {
        path: 'usuarios',
        title: 'Usuários | BoraFazer',
        canActivate: [administradorGuard],
        loadComponent: () => import('./pages/usuarios').then((m) => m.Usuarios),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
