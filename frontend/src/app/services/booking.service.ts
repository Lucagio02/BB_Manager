import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Booking, BookingCreateRequest, PaymentCheckoutResponse } from '../models/booking.model';

@Injectable({
  providedIn: 'root'
})
export class BookingService {
  private readonly apiUrl = 'http://localhost:8080/api/bookings';
  private readonly paymentsUrl = 'http://localhost:8080/api/payments';

  constructor(private http: HttpClient) {}

  createBooking(request: BookingCreateRequest): Observable<Booking> {
    return this.http.post<Booking>(this.apiUrl, request);
  }

  confirmBooking(id: number): Observable<Booking> {
    return this.http.put<Booking>(`${this.apiUrl}/${id}/confirm`, {});
  }

  cancelBooking(id: number): Observable<Booking> {
    return this.http.put<Booking>(`${this.apiUrl}/${id}/cancel`, {});
  }

  getMyBookings(): Observable<Booking[]> {
    return this.http.get<Booking[]>(`${this.apiUrl}/my`);
  }

  getBookingById(id: number): Observable<Booking> {
    return this.http.get<Booking>(`${this.apiUrl}/${id}`);
  }

  startCheckout(bookingId: number, metodoPagamento: 'PAGA_ORA' | 'GARANZIA_7GG'): Observable<PaymentCheckoutResponse> {
    return this.http.post<PaymentCheckoutResponse>(`${this.paymentsUrl}/checkout`, {
      bookingId,
      metodoPagamento
    });
  }

  completePayment(bookingId: number): Observable<PaymentCheckoutResponse> {
    return this.http.post<PaymentCheckoutResponse>(`${this.paymentsUrl}/${bookingId}/complete`, {});
  }
}
