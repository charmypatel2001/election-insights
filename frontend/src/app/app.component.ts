import { Component } from '@angular/core';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatToolbarModule, MatButtonModule, MatIconModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {
  readonly navLinks = [
    { path: '/dashboard',      label: 'Dashboard',      icon: 'bar_chart' },
    { path: '/constituencies', label: 'Constituencies', icon: 'map' },
    { path: '/insights',       label: 'Insights',       icon: 'insights' },
    { path: '/heatmap',        label: 'Heatmap',        icon: 'grid_view' },
    { path: '/politicians',    label: 'Politicians',    icon: 'people' },
    { path: '/admin',          label: 'Admin',          icon: 'upload_file' }
  ];
}
