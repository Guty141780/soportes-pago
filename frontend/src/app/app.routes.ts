import { Routes } from '@angular/router';

import { adminGuard } from './core/guards/admin.guard';
import { AdminCargueMasivo } from './pages/admin-cargue-masivo/admin-cargue-masivo';
import { AdminDashboard } from './pages/admin-dashboard/admin-dashboard';
import { AdminDetail } from './pages/admin-detail/admin-detail';
import { Login } from './pages/login/login';
import { PublicSupport } from './pages/public-support/public-support';

export const routes: Routes = [
  { path: '', component: PublicSupport },
  { path: 'admin/login', component: Login },
  { path: 'admin/soportes', component: AdminDashboard, canActivate: [adminGuard] },
  { path: 'admin/soportes/:id', component: AdminDetail, canActivate: [adminGuard] },
  { path: 'admin/cargue-masivo', component: AdminCargueMasivo, canActivate: [adminGuard] },
  { path: '**', redirectTo: '' },
];
