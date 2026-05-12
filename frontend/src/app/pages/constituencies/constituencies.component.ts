import {
  Component, OnInit, ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormControl } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ElectionService, ConstituencyListItem, StateDto, PartyDto } from '../../core/election.service';
import { PartyChipComponent } from '../../shared/party-chip.component';

@Component({
  selector: 'app-constituencies',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, RouterLink, ReactiveFormsModule, MatCardModule, MatTableModule,
    MatPaginatorModule, MatSelectModule, MatFormFieldModule, MatInputModule, MatIconModule, PartyChipComponent],
  templateUrl: './constituencies.component.html',
  styleUrl: './constituencies.component.scss'
})
export class ConstituenciesComponent implements OnInit {
  private svc        = inject(ElectionService);
  private cdr        = inject(ChangeDetectorRef);
  private destroyRef = inject(DestroyRef);

  loading = true;
  rows: ConstituencyListItem[] = [];
  totalElements = 0;
  pageSize = 20;
  pageIndex = 0;

  states: StateDto[] = [];
  parties: PartyDto[] = [];

  search    = new FormControl('');
  stateCtrl = new FormControl('');
  partyCtrl = new FormControl('');

  columns = ['name', 'state', 'winner', 'totalVotes', 'margin'];

  ngOnInit() {
    this.svc.listStates()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(s => { this.states = s; this.cdr.markForCheck(); });

    this.svc.listParties()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(p => { this.parties = p; this.cdr.markForCheck(); });

    this.load();

    this.search.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => { this.pageIndex = 0; this.load(); });

    this.stateCtrl.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => { this.pageIndex = 0; this.load(); });

    this.partyCtrl.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => { this.pageIndex = 0; this.load(); });
  }

  load() {
    this.loading = true;
    this.svc.listConstituencies(1, {
      q:     this.search.value    ?? '',
      state: this.stateCtrl.value ?? '',
      party: this.partyCtrl.value ?? '',
      page:  this.pageIndex,
      size:  this.pageSize
    }).pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: p => {
          this.rows = p.content;
          this.totalElements = p.totalElements;
          this.loading = false;
          this.cdr.markForCheck();
        }
      });
  }

  onPage(e: PageEvent) {
    this.pageIndex = e.pageIndex;
    this.pageSize  = e.pageSize;
    this.load();
  }

  fmt(n: number): string { return new Intl.NumberFormat('en-US').format(n); }
}
