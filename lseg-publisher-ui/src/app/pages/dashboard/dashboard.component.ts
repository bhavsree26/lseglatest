import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subscription, interval, switchMap, startWith } from 'rxjs';
import { BasketPrice } from '../../models/basket-price';
import { WorkflowStatus } from '../../models/workflow-status';
import { PublisherApiService } from '../../services/publisher-api.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly api = inject(PublisherApiService);
  private sub?: Subscription;

  prices: BasketPrice[] = [];
  workflow: WorkflowStatus[] = [];
  error = '';
  loading = false;

  draft: BasketPrice = {
    basketName: 'MANUAL-BASKET',
    bidPrice: 100,
    askPrice: 101,
    lastPrice: 100.5,
    currency: 'USD',
    publishTime: new Date().toISOString()
  };

  ngOnInit(): void {
    this.sub = interval(3000)
      .pipe(
        startWith(0),
        switchMap(() => this.api.listPrices())
      )
      .subscribe({
        next: (p) => (this.prices = p),
        error: (e) => (this.error = String(e))
      });
    this.refreshWorkflow();
  }

  ngOnDestroy(): void {
    this.sub?.unsubscribe();
  }

  refreshWorkflow(): void {
    this.loading = true;
    this.api.listWorkflow().subscribe({
      next: (w) => {
        this.workflow = w;
        this.loading = false;
      },
      error: (e) => {
        this.error = String(e);
        this.loading = false;
      }
    });
  }

  publishManual(): void {
    this.draft.publishTime = new Date().toISOString();
    this.api.publish(this.draft).subscribe({
      next: () => this.refreshWorkflow(),
      error: (e) => (this.error = String(e))
    });
  }

  phaseClass(phase: string): string {
    switch (phase) {
      case 'PUBLISH_OK':
        return 'ok';
      case 'PUBLISH_FAILED':
        return 'fail';
      case 'PRICE_THRESHOLD_BREACHED':
        return 'threshold';
      case 'PUBLISHING_TO_LSEG':
        return 'busy';
      default:
        return '';
    }
  }
}
