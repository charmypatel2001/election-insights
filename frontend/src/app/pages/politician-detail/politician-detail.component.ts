import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatTableModule } from '@angular/material/table';
import { MatChipsModule } from '@angular/material/chips';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ElectionService, PoliticianProfile } from '../../core/election.service';

@Component({
  selector: 'app-politician-detail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    MatCardModule, MatIconModule, MatButtonModule,
    MatTableModule, MatChipsModule, MatProgressSpinnerModule, MatTooltipModule
  ],
  templateUrl: './politician-detail.component.html',
  styleUrl: './politician-detail.component.scss'
})
export class PoliticianDetailComponent implements OnInit {
  private svc        = inject(ElectionService);
  private route      = inject(ActivatedRoute);
  private router     = inject(Router);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  profile: PoliticianProfile | null = null;
  loading = true;
  error   = false;

  displayedColumns = ['year', 'type', 'constituency', 'state', 'votes', 'voteShare', 'margin', 'result'];

  ngOnInit() {
    const name = decodeURIComponent(this.route.snapshot.paramMap.get('name') ?? '');
    this.svc.getPoliticianProfile(name)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: p => {
          this.profile = p;
          this.loading = false;
          this.cdr.markForCheck();
        },
        error: () => {
          this.error   = true;
          this.loading = false;
          this.cdr.markForCheck();
        }
      });
  }

  winRate(): string {
    if (!this.profile?.totalElections) return '0%';
    return Math.round((this.profile.wins / this.profile.totalElections) * 100) + '%';
  }

  goConstituency(id: number) {
    this.router.navigate(['/constituency', id]);
  }

  back() {
    this.router.navigate(['/politicians']);
  }
}
