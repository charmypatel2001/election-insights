import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatIconModule } from '@angular/material/icon';
import { NgChartsModule } from 'ng2-charts';
import { ChartConfiguration } from 'chart.js';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ElectionService, ElectionSummary, PartyTally } from '../../core/election.service';
import { PartyChipComponent } from '../../shared/party-chip.component';
import { PodiumComponent } from '../../shared/podium.component';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule, MatCardModule, MatTableModule, MatIconModule,
    NgChartsModule, PartyChipComponent, PodiumComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private svc        = inject(ElectionService);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  loading = true;
  summary: ElectionSummary | null = null;
  tally: PartyTally[] = [];

  tallyColumns = ['party', 'seats', 'voteShare'];

  barData: ChartConfiguration<'bar'>['data'] = { labels: [], datasets: [] };
  barOptions: ChartConfiguration<'bar'>['options'] = {
    indexAxis: 'y',
    responsive: true,
    plugins: { legend: { display: false } },
    scales: {
      x: { beginAtZero: true, grid: { color: 'rgba(0,0,0,0.05)' } },
      y: { grid: { display: false } }
    }
  };

  ngOnInit() {
    this.svc.getSummary()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: s => { this.summary = s; this.check(); } });

    this.svc.getPartyTally()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: t => {
          this.tally = t;
          this.barData = {
            labels: t.map(p => p.partyAbbr),
            datasets: [{
              data: t.map(p => p.seats),
              backgroundColor: t.map(p => p.colorHex + 'cc'),
              borderColor: t.map(p => p.colorHex),
              borderWidth: 1,
              borderRadius: 4
            }]
          };
          this.loading = false;
          this.check();
        }
      });
  }

  private check() { this.cdr.markForCheck(); }

  fmt(n: number): string { return new Intl.NumberFormat('en-US').format(n); }
}
