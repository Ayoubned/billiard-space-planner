import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
  CreateEquipmentRequest,
  EquipmentCategory,
  EquipmentListParams,
  EquipmentPage,
  EquipmentProduct,
  UpdateEquipmentRequest,
} from '../../../core/models/equipment.model';

@Injectable({
  providedIn: 'root',
})
export class EquipmentService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = '/api/v1/equipment';

  getCategories(): Observable<EquipmentCategory[]> {
    return this.http.get<EquipmentCategory[]>(`${this.apiUrl}/categories`);
  }

  getEquipment(params: EquipmentListParams = {}): Observable<EquipmentPage> {
    let httpParams = new HttpParams();

    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        httpParams = httpParams.set(key, String(value));
      }
    });

    return this.http.get<EquipmentPage>(this.apiUrl, {
      params: httpParams,
    });
  }

  getEquipmentById(id: string): Observable<EquipmentProduct> {
    return this.http.get<EquipmentProduct>(`${this.apiUrl}/${id}`);
  }

  createEquipment(request: CreateEquipmentRequest): Observable<EquipmentProduct> {
    return this.http.post<EquipmentProduct>(this.apiUrl, request);
  }

  updateEquipment(
    id: string,
    request: UpdateEquipmentRequest,
  ): Observable<EquipmentProduct> {
    return this.http.put<EquipmentProduct>(`${this.apiUrl}/${id}`, request);
  }

  deleteEquipment(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
