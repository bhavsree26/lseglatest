import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { BasketPrice } from '../models/basket-price';
import { WorkflowStatus } from '../models/workflow-status';

@Injectable({ providedIn: 'root' })
export class PublisherApiService {
  private readonly http = inject(HttpClient);

  listPrices(): Observable<BasketPrice[]> {
    return this.http.get<BasketPrice[]>('/api/v1/prices');
  }

  listWorkflow(): Observable<WorkflowStatus[]> {
    return this.http.get<WorkflowStatus[]>('/api/v1/workflow-status');
  }

  publish(price: BasketPrice): Observable<unknown> {
    return this.http.post('/api/v1/prices/publish', price, { observe: 'body' });
  }
}
