import {
  Component, OnInit, AfterViewInit, OnDestroy,
  ElementRef, ViewChild,
  ChangeDetectionStrategy, ChangeDetectorRef,
  DestroyRef, NgZone, inject
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import * as d3 from 'd3';
import { ElectionService, HeatmapItem } from '../../core/election.service';

const GEOJSON_URL =
  'https://raw.githubusercontent.com/datameet/maps/master/parliamentary-constituencies/india-constituencies-unified.geojson';

@Component({
  selector: 'app-heatmap',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule, MatCardModule, MatButtonToggleModule,
    MatIconModule, MatProgressSpinnerModule, FormsModule
  ],
  templateUrl: './heatmap.component.html',
  styleUrl: './heatmap.component.scss'
})
export class HeatmapComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('mapContainer') mapContainerRef!: ElementRef<HTMLDivElement>;

  private svc        = inject(ElectionService);
  private router     = inject(Router);
  private cdr        = inject(ChangeDetectorRef);
  private zone       = inject(NgZone);
  private destroyRef = inject(DestroyRef);

  loading    = true;
  geoError   = false;
  mode: 'party' | 'margin' = 'party';

  private items: HeatmapItem[]            = [];
  private byName = new Map<string, HeatmapItem>();
  private geoJson: any                    = null;
  private dataReady   = false;
  private geoReady    = false;
  private viewReady   = false;
  private svg: d3.Selection<SVGSVGElement, unknown, null, undefined> | null = null;
  private gGroup: d3.Selection<SVGGElement, unknown, null, undefined>  | null = null;

  legend: { abbr: string; color: string }[] = [];

  ngOnInit() {
    this.svc.getHeatmap()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: items => {
          this.items = items;
          for (const it of items) {
            // normalise: "Mumbai North" → "mumbai north"
            this.byName.set(it.constituencyName.trim().toLowerCase(), it);
          }
          this.legend  = this.buildLegend(items);
          this.dataReady = true;
          this.tryRender();
        }
      });

    d3.json(GEOJSON_URL).then((geo: any) => {
      this.geoJson  = geo;
      this.geoReady = true;
      this.zone.run(() => this.tryRender());
    }).catch(() => {
      this.zone.run(() => {
        this.geoError = true;
        this.loading  = false;
        this.cdr.markForCheck();
      });
    });
  }

  ngAfterViewInit() {
    this.viewReady = true;
    this.tryRender();
  }

  ngOnDestroy() {
    if (this.svg) this.svg.selectAll('*').remove();
  }

  private tryRender() {
    if (!this.dataReady || !this.geoReady || !this.viewReady) return;
    this.loading = false;
    this.cdr.markForCheck();
    // defer one tick so the container has dimensions
    setTimeout(() => this.drawMap(), 0);
  }

  // ── draw ───────────────────────────────────────────────────────────────────

  private drawMap() {
    const container = this.mapContainerRef?.nativeElement;
    if (!container || !this.geoJson) return;

    const width  = container.clientWidth  || 900;
    const height = Math.min(width * 1.15, 720);

    // Remove old SVG if re-drawing
    d3.select(container).selectAll('svg').remove();

    this.svg = d3.select(container)
      .append('svg')
      .attr('width',  '100%')
      .attr('height', height)
      .attr('viewBox', `0 0 ${width} ${height}`);

    const projection = d3.geoMercator().fitSize([width, height], this.geoJson);
    const pathGen    = d3.geoPath().projection(projection);

    this.gGroup = this.svg.append('g');

    // tooltip div
    const tip = d3.select(container).select<HTMLDivElement>('.map-tip');

    this.gGroup.selectAll<SVGPathElement, any>('path')
      .data(this.geoJson.features as any[])
      .join('path')
        .attr('d',           (f: any) => pathGen(f as any) ?? '')
        .attr('fill',        (f: any) => this.fillColor(f))
        .attr('stroke',      '#ffffff')
        .attr('stroke-width', 0.4)
        .style('cursor',     (f: any) => this.itemFor(f) ? 'pointer' : 'default')
        .on('mouseover', (event, f: any) => {
          const item = this.itemFor(f);
          const name = this.geoName(f);
          const state = f.properties?.ST_NAME ?? f.properties?.state ?? '';

          d3.select(event.currentTarget as SVGPathElement)
            .attr('stroke', '#fff')
            .attr('stroke-width', 1.5);

          const [mx, my] = d3.pointer(event, container);
          tip.style('opacity', '1')
             .style('left', `${mx + 14}px`)
             .style('top',  `${my - 10}px`)
             .html(item
               ? `<strong>${item.constituencyName}</strong><br>
                  <span style="color:#5a6e82">${item.state}</span><br>
                  <span class="tip-dot" style="background:${item.winnerColor}"></span>
                  <b>${item.winnerParty}</b> &nbsp;·&nbsp; Margin <b>${item.marginPct}%</b>`
               : `<strong>${name}</strong><br>
                  <span style="color:#5a6e82">${state}</span><br>
                  <span style="color:#aaa">No data</span>`);
        })
        .on('mousemove', (event: MouseEvent) => {
          const [mx, my] = d3.pointer(event, container);
          tip.style('left', `${mx + 14}px`)
             .style('top',  `${my - 10}px`);
        })
        .on('mouseout', (event: MouseEvent) => {
          d3.select(event.currentTarget as SVGPathElement)
            .attr('stroke', '#ffffff')
            .attr('stroke-width', 0.4);
          tip.style('opacity', '0');
        })
        .on('click', (_: MouseEvent, f: any) => {
          const item = this.itemFor(f);
          if (item) this.zone.run(() => this.router.navigate(['/constituency', item.constituencyId]));
        });

    // zoom + pan
    const zoom = d3.zoom<SVGSVGElement, unknown>()
      .scaleExtent([1, 10])
      .on('zoom', ev => this.gGroup!.attr('transform', ev.transform.toString()));

    this.svg.call(zoom);
  }

  // ── mode toggle ────────────────────────────────────────────────────────────

  redraw() {
    if (!this.gGroup) return;
    this.gGroup.selectAll<SVGPathElement, any>('path')
      .attr('fill', (f: any) => this.fillColor(f));
  }

  // ── helpers ────────────────────────────────────────────────────────────────

  private itemFor(f: any): HeatmapItem | undefined {
    const name = this.geoName(f).trim().toLowerCase();
    // exact match first
    if (this.byName.has(name)) return this.byName.get(name);
    // remove trailing constituency number in parens e.g. "lucknow (85)"
    const stripped = name.replace(/\s*\(\d+\)\s*$/, '').trim();
    return this.byName.get(stripped);
  }

  private geoName(f: any): string {
    const p = f.properties ?? {};
    return (p.PC_NAME ?? p.Constituency_Name ?? p.CONSTITUENCY ?? p.NAME ?? '').toString();
  }

  private fillColor(f: any): string {
    const item = this.itemFor(f);
    if (!item) return '#d4dce5';
    if (this.mode === 'party') return item.winnerColor;
    const alpha = Math.min(1, 0.18 + (item.marginPct / 45) * 0.82);
    return this.withAlpha(item.winnerColor, alpha);
  }

  private withAlpha(hex: string, a: number): string {
    if (!hex?.startsWith('#') || hex.length < 7) return `rgba(100,100,100,${a})`;
    const r = parseInt(hex.slice(1, 3), 16);
    const g = parseInt(hex.slice(3, 5), 16);
    const b = parseInt(hex.slice(5, 7), 16);
    return `rgba(${r},${g},${b},${a})`;
  }

  private buildLegend(items: HeatmapItem[]): { abbr: string; color: string }[] {
    const freq = new Map<string, { color: string; count: number }>();
    for (const it of items) {
      const e = freq.get(it.winnerParty);
      if (e) e.count++;
      else freq.set(it.winnerParty, { color: it.winnerColor, count: 1 });
    }
    return Array.from(freq.entries())
      .sort((a, b) => b[1].count - a[1].count)
      .slice(0, 10)
      .map(([abbr, v]) => ({ abbr, color: v.color }));
  }
}
