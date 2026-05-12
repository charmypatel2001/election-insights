import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, Input, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatBadgeModule } from '@angular/material/badge';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { NgChartsModule } from 'ng2-charts';
import { ChartConfiguration } from 'chart.js';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ElectionService, ConstituencyResult } from '../../core/election.service';
import { PartyChipComponent } from '../../shared/party-chip.component';

@Component({
  selector: 'app-constituency-detail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, MatCardModule, MatTableModule, MatBadgeModule, MatIconModule, MatChipsModule, NgChartsModule, PartyChipComponent],
  templateUrl: './constituency-detail.component.html',
  styleUrl: './constituency-detail.component.scss'
})
export class ConstituencyDetailComponent implements OnInit {
  @Input() id!: string;

  private svc        = inject(ElectionService);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  loading = true;
  result: ConstituencyResult | null = null;

  columns = ['name', 'party', 'votes', 'voteShare'];

  barData: ChartConfiguration<'bar'>['data'] = { labels: [], datasets: [] };
  barOptions: ChartConfiguration<'bar'>['options'] = {
    indexAxis: 'y',
    responsive: true,
    plugins: { legend: { display: false } },
    scales: { x: { beginAtZero: true } }
  };

  ngOnInit() {
    this.svc.getConstituencyResult(+this.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: r => {
          this.result = r;
          this.barData = {
            labels: r.candidates.map(c => (c.isWinner ? '🏆 ' : '') + c.name),
            datasets: [{
              data: r.candidates.map(c => c.votes),
              backgroundColor: r.candidates.map(c => c.partyColor),
              borderWidth: 0
            }]
          };
          this.loading = false;
          this.cdr.markForCheck();
        }
      });
  }

  fmt(n: number): string { return new Intl.NumberFormat('en-US').format(n); }
}
