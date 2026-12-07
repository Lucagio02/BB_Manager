import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DailyRate, DailyRateRangeRequest, Room, RoomRequest } from '../models/room.model';
import { Booking } from '../models/booking.model';

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private readonly apiUrl = 'http://localhost:8080/api/admin';

  constructor(private http: HttpClient) {}

  createRoom(room: RoomRequest): Observable<Room> {
    return this.http.post<Room>(`${this.apiUrl}/rooms`, room);
  }

  updateRoom(id: number, room: RoomRequest): Observable<Room> {
    return this.http.put<Room>(`${this.apiUrl}/rooms/${id}`, room);
  }

  deleteRoom(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/rooms/${id}`);
  }

  uploadImage(file: File): Observable<{ imageUrl: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ imageUrl: string }>(`${this.apiUrl}/upload`, formData);
  }

  setDailyRatesRange(roomId: number, request: DailyRateRangeRequest): Observable<DailyRate[]> {
    return this.http.post<DailyRate[]>(`${this.apiUrl}/rooms/${roomId}/daily-rates-range`, request);
  }

  getAllBookings(stato?: string): Observable<Booking[]> {
    let params = new HttpParams();
    if (stato && stato !== 'TUTTI') {
      params = params.set('stato', stato);
    }
    return this.http.get<Booking[]>(`${this.apiUrl}/bookings`, { params });
  }

  getBookingsByRoom(roomId: number): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${this.apiUrl}/rooms/${roomId}/bookings`);
  }
}
