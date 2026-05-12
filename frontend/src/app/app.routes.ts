import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'dashboard',
    loadComponent: () => import('./pages/dashboard/dashboard.component').then(m => m.DashboardComponent)
  },
  {
    path: 'constituencies',
    loadComponent: () => import('./pages/constituencies/constituencies.component').then(m => m.ConstituenciesComponent)
  },
  {
    path: 'constituency/:id',
    loadComponent: () => import('./pages/constituency-detail/constituency-detail.component').then(m => m.ConstituencyDetailComponent)
  },
  {
    path: 'insights',
    loadComponent: () => import('./pages/insights/insights.component').then(m => m.InsightsComponent)
  },
  {
    path: 'heatmap',
    loadComponent: () => import('./pages/heatmap/heatmap.component').then(m => m.HeatmapComponent)
  },
  {
    path: 'politicians',
    loadComponent: () => import('./pages/politicians/politicians.component').then(m => m.PoliticiansComponent)
  },
  {
    path: 'politician/:name',
    loadComponent: () => import('./pages/politician-detail/politician-detail.component').then(m => m.PoliticianDetailComponent)
  },
  {
    path: 'admin',
    loadComponent: () => import('./pages/admin/admin.component').then(m => m.AdminComponent)
  },
  { path: '**', redirectTo: 'dashboard' }
];
