import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-party-chip',
  standalone: true,
  imports: [CommonModule],
  template: `<span class="chip" [style.background]="color" [style.color]="textColor">{{ abbr }}</span>`,
  styles: [`
    .chip {
      display: inline-block;
      padding: 2px 8px;
      border-radius: 12px;
      font-size: 0.75rem;
      font-weight: 600;
      letter-spacing: 0.3px;
    }
  `]
})
export class PartyChipComponent {
  @Input() abbr = '';
  @Input() color = '#808080';

  get textColor(): string {
    const hex = this.color.replace('#', '');
    const r = parseInt(hex.slice(0, 2), 16);
    const g = parseInt(hex.slice(2, 4), 16);
    const b = parseInt(hex.slice(4, 6), 16);
    return (r * 0.299 + g * 0.587 + b * 0.114) > 128 ? '#000' : '#fff';
  }
}
