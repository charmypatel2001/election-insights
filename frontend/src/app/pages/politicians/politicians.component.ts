import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';
import { ElectionService, PoliticianListItem } from '../../core/election.service';

@Component({
  selector: 'app-politicians',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule, ReactiveFormsModule,
    MatCardModule, MatFormFieldModule, MatInputModule,
    MatIconModule, MatButtonModule, MatPaginatorModule,
    MatProgressSpinnerModule, MatChipsModule
  ],
  templateUrl: './politicians.component.html',
  styleUrl: './politicians.component.scss'
})
export class PoliticiansComponent implements OnInit {
  private svc        = inject(ElectionService);
  private router     = inject(Router);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  search = new FormControl('');

  politicians: PoliticianListItem[] = [];
  totalElements = 0;
  page  = 0;
  size  = 20;
  loading = true;

  ngOnInit() {
    this.load();
    this.search.valueChanges.pipe(
      debounceTime(350),
      distinctUntilChanged(),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.page = 0;
      this.load();
    });
  }

  load() {
    this.loading = true;
    this.cdr.markForCheck();
    this.svc.searchPoliticians({
      q: this.search.value || undefined,
      page: this.page,
      size: this.size
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: res => {
        this.politicians    = res.content;
        this.totalElements  = res.totalElements;
        this.loading        = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  onPage(e: PageEvent) {
    this.page = e.pageIndex;
    this.size = e.pageSize;
    this.load();
  }

  openProfile(name: string) {
    this.router.navigate(['/politician', encodeURIComponent(name)]);
  }

  winRate(p: PoliticianListItem): string {
    if (!p.totalElections) return '0%';
    return Math.round((p.wins / p.totalElections) * 100) + '%';
  }
}
