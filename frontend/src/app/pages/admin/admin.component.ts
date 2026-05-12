import { Component, ChangeDetectionStrategy, ChangeDetectorRef, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ReactiveFormsModule, FormControl } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ElectionService, IngestResult } from '../../core/election.service';

@Component({
  selector: 'app-admin',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, RouterLink, ReactiveFormsModule, MatCardModule, MatButtonModule,
    MatIconModule, MatFormFieldModule, MatInputModule, MatProgressBarModule],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.scss'
})
export class AdminComponent {
  private svc = inject(ElectionService);
  private cdr = inject(ChangeDetectorRef);

  electionId = new FormControl(1);
  selectedFile: File | null = null;
  uploading = false;
  result: IngestResult | null = null;
  error = '';

  onFileSelect(event: Event) {
    const input = event.target as HTMLInputElement;
    this.selectedFile = input.files?.[0] ?? null;
    this.result = null;
    this.error = '';
    this.cdr.markForCheck();
  }

  upload() {
    if (!this.selectedFile) return;
    this.uploading = true;
    this.result = null;
    this.error = '';
    this.svc.uploadResults(this.selectedFile, this.electionId.value ?? 1).subscribe({
      next: r => { this.result = r; this.uploading = false; this.cdr.markForCheck(); },
      error: e => { this.error = e.error?.error ?? 'Upload failed'; this.uploading = false; this.cdr.markForCheck(); }
    });
  }
}
