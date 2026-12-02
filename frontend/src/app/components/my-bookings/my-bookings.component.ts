import { Component, OnInit, OnDestroy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { BookingService } from '../../services/booking.service';
import { Booking } from '../../models/booking.model';

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './my-bookings.component.html',
  styleUrl: './my-bookings.component.css'
})
export class MyBookingsComponent implements OnInit, OnDestroy {
  private bookingService = inject(BookingService);

  bookings: Booking[] = [];
  loading = true;
  errorMessage = '';
  actionSuccessMessage = '';
  actionErrorMessage = '';

  // Timer per aggiornare i secondi rimanenti per le prenotazioni IN_ATTESA
  private timerInterval: any;

  ngOnInit(): void {
    this.loadBookings();
    // Aggiorna il conto alla rovescia ogni 5 secondi
    this.timerInterval = setInterval(() => {}, 5000);
  }

  ngOnDestroy(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }

  loadBookings(): void {
    this.loading = true;
    this.bookingService.getMyBookings().subscribe({
      next: (data) => {
        this.bookings = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = 'Errore nel caricamento delle prenotazioni: ' + (err.error?.message || err.message);
        this.loading = false;
      }
    });
  }

  onConfirm(bookingId: number): void {
    this.actionSuccessMessage = '';
    this.actionErrorMessage = '';

    this.bookingService.confirmBooking(bookingId).subscribe({
      next: (updated) => {
        this.actionSuccessMessage = `Prenotazione #${bookingId} confermata con successo!`;
        this.loadBookings();
      },
      error: (err) => {
        this.actionErrorMessage = err.error?.message || 'Impossibile confermare: tempo scaduto o errore server.';
        this.loadBookings();
      }
    });
  }

  onCancel(bookingId: number): void {
    if (!confirm('Sei sicuro di voler annullare questa prenotazione?')) return;

    this.actionSuccessMessage = '';
    this.actionErrorMessage = '';

    this.bookingService.cancelBooking(bookingId).subscribe({
      next: () => {
        this.actionSuccessMessage = `Prenotazione #${bookingId} annullata.`;
        this.loadBookings();
      },
      error: (err) => {
        this.actionErrorMessage = err.error?.message || 'Errore durante la cancellazione.';
      }
    });
  }

  // Calcola i minuti rimanenti dei 10 minuti di blocco
  getRemainingMinutes(createdAt: string): number {
    const created = new Date(createdAt).getTime();
    const expires = created + 10 * 60 * 1000;
    const diffMs = expires - Date.now();
    return Math.max(0, Math.ceil(diffMs / (60 * 1000)));
  }
}
