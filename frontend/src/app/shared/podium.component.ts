import { Component, Input, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { PartyTally } from '../core/election.service';

@Component({
  selector: 'app-podium',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule],
  template: `
    <div class="podium-wrap" *ngIf="top3.length">
      <div class="podium-title">Party Standings</div>
      <div class="podium-stage">

        <!-- 2nd place — left -->
        <div class="podium-slot second" *ngIf="top3[1]" style="animation-delay:200ms">
          <div class="medal">🥈</div>
          <div class="abbr-chip" [style.background]="top3[1].colorHex">{{ top3[1].partyAbbr }}</div>
          <div class="seats-label">{{ top3[1].seats }}<span class="seats-unit"> seats</span></div>
          <div class="block second-block" [style.background]="top3[1].colorHex">
            <span class="rank-num">2</span>
          </div>
        </div>

        <!-- 1st place — center -->
        <div class="podium-slot first" *ngIf="top3[0]" style="animation-delay:0ms">
          <div class="medal">🥇</div>
          <div class="abbr-chip first-chip" [style.background]="top3[0].colorHex">{{ top3[0].partyAbbr }}</div>
          <div class="seats-label first-seats">{{ top3[0].seats }}<span class="seats-unit"> seats</span></div>
          <div class="block first-block" [style.background]="top3[0].colorHex">
            <span class="rank-num">1</span>
          </div>
        </div>

        <!-- 3rd place — right -->
        <div class="podium-slot third" *ngIf="top3[2]" style="animation-delay:350ms">
          <div class="medal">🥉</div>
          <div class="abbr-chip" [style.background]="top3[2].colorHex">{{ top3[2].partyAbbr }}</div>
          <div class="seats-label">{{ top3[2].seats }}<span class="seats-unit"> seats</span></div>
          <div class="block third-block" [style.background]="top3[2].colorHex">
            <span class="rank-num">3</span>
          </div>
        </div>

      </div>
    </div>
  `,
  styles: [`
    .podium-wrap {
      padding: 8px 0 0;
      text-align: center;
    }
    .podium-title {
      font-size: 0.75rem;
      font-weight: 600;
      letter-spacing: 1px;
      text-transform: uppercase;
      color: var(--text-2, #888);
      margin-bottom: 12px;
    }
    .podium-stage {
      display: flex;
      align-items: flex-end;
      justify-content: center;
      gap: 6px;
      height: 220px;
    }
    .podium-slot {
      display: flex;
      flex-direction: column;
      align-items: center;
      animation: riseUp 600ms ease-out both;
    }
    @keyframes riseUp {
      from { opacity: 0; transform: translateY(40px); }
      to   { opacity: 1; transform: translateY(0); }
    }
    .medal { font-size: 1.5rem; margin-bottom: 4px; }
    .abbr-chip {
      padding: 3px 10px;
      border-radius: 20px;
      font-size: 0.78rem;
      font-weight: 700;
      color: #fff;
      margin-bottom: 4px;
      letter-spacing: 0.5px;
    }
    .first-chip { padding: 4px 14px; font-size: 0.9rem; }
    .seats-label {
      font-size: 1rem;
      font-weight: 700;
      color: var(--text-1, #222);
      margin-bottom: 6px;
    }
    .first-seats { font-size: 1.25rem; }
    .seats-unit { font-size: 0.72rem; font-weight: 400; color: var(--text-2, #888); }
    .block {
      border-radius: 6px 6px 0 0;
      display: flex;
      align-items: center;
      justify-content: center;
      width: 80px;
      opacity: 0.92;
    }
    .first-block  { height: 130px; width: 94px; }
    .second-block { height: 95px; }
    .third-block  { height: 65px; }
    .rank-num {
      font-size: 1.6rem;
      font-weight: 800;
      color: rgba(255,255,255,0.65);
    }
  `]
})
export class PodiumComponent {
  @Input() set parties(val: PartyTally[]) {
    this.top3 = val.slice(0, 3);
  }
  top3: PartyTally[] = [];
}
