import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Recommendation, RecommendationRequest } from '../models/recommendation.model';

@Injectable({
  providedIn: 'root'
})
export class RecommendationService {
  private readonly apiUrl = 'http://localhost:8080/api/recommendations';

  constructor(private http: HttpClient) {}

  getAll(categoria?: string): Observable<Recommendation[]> {
    let params = new HttpParams();
    if (categoria && categoria !== 'TUTTI') {
      params = params.set('categoria', categoria);
    }
    return this.http.get<Recommendation[]>(this.apiUrl, { params });
  }

  create(request: RecommendationRequest): Observable<Recommendation> {
    return this.http.post<Recommendation>(this.apiUrl, request);
  }

  update(id: number, request: RecommendationRequest): Observable<Recommendation> {
    return this.http.put<Recommendation>(`${this.apiUrl}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
