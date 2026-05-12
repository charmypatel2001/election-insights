import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatIconModule } from '@angular/material/icon';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ElectionService, CloseContest } from '../../core/election.service';
import { PartyChipComponent } from '../../shared/party-chip.component';

@Component({
  selector: 'app-insights',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, RouterLink, MatCardModule, MatTableModule, MatTooltipModule, MatIconModule, PartyChipComponent],
  templateUrl: './insights.component.html',
  styleUrl: './insights.component.scss'
})
export class InsightsComponent implements OnInit {
  private svc        = inject(ElectionService);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  loading = true;
  contests: CloseContest[] = [];
  columns = ['rank', 'constituency', 'winner', 'runnerUp', 'margin', 'marginPct'];

  ngOnInit() {
    this.svc.getCloseContests(1, 50)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: c => { this.contests = c; this.loading = false; this.cdr.markForCheck(); }
      });
  }

  fmt(n: number): string { return new Intl.NumberFormat('en-US').format(n); }
}
