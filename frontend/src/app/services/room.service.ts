import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DailyRate, PriceCalculationRequest, PriceCalculationResponse, Room } from '../models/room.model';

@Injectable({
  providedIn: 'root'
})
export class RoomService {
  private readonly apiUrl = 'http://localhost:8080/api/rooms';

  constructor(private http: HttpClient) {}

  getAllRooms(onlyAvailable = false): Observable<Room[]> {
    const params = new HttpParams().set('onlyAvailable', onlyAvailable.toString());
    return this.http.get<Room[]>(this.apiUrl, { params });
  }

  getRoomById(id: number): Observable<Room> {
    return this.http.get<Room>(`${this.apiUrl}/${id}`);
  }

  calculatePrice(request: PriceCalculationRequest): Observable<PriceCalculationResponse> {
    return this.http.post<PriceCalculationResponse>(`${this.apiUrl}/calculate-price`, request);
  }

  getDailyRates(roomId: number, startDate: string, endDate: string): Observable<DailyRate[]> {
    const params = new HttpParams()
      .set('start', startDate)
      .set('end', endDate);
    return this.http.get<DailyRate[]>(`${this.apiUrl}/${roomId}/daily-rates`, { params });
  }
}
