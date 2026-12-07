import { ChangeDetectorRef, Component, OnInit, OnDestroy, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { BookingService } from '../../services/booking.service';
import { Booking } from '../../models/booking.model';

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './my-bookings.component.html',
  styleUrl: './my-bookings.component.css'
})
export class MyBookingsComponent implements OnInit, OnDestroy {
  private bookingService = inject(BookingService);
  private cdr = inject(ChangeDetectorRef);

  bookings: Booking[] = [];
  loading = true;
  processingId: number | null = null;
  errorMessage = '';
  actionSuccessMessage = '';
  actionErrorMessage = '';

  private timerInterval: any;

  ngOnInit(): void {
    this.loadBookings();
    this.timerInterval = setInterval(() => {
      this.cdr.markForCheck();
    }, 5000);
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
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = 'Errore nel caricamento delle prenotazioni: ' + (err.error?.message || err.message);
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  onCheckout(bookingId: number, metodo: 'PAGA_ORA' | 'GARANZIA_7GG'): void {
    this.actionSuccessMessage = '';
    this.actionErrorMessage = '';
    this.processingId = bookingId;

    this.bookingService.startCheckout(bookingId, metodo).subscribe({
      next: (res) => {
        this.processingId = null;
        if (res.mode === 'STRIPE' && res.checkoutUrl) {
          window.location.href = res.checkoutUrl;
          return;
        }
        this.actionSuccessMessage = res.message;
        this.cdr.markForCheck();
        this.loadBookings();
      },
      error: (err) => {
        this.processingId = null;
        this.actionErrorMessage = err.error?.message || 'Impossibile completare l\'operazione.';
        this.cdr.markForCheck();
        this.loadBookings();
      }
    });
  }

  onCompleteSaldo(bookingId: number): void {
    this.actionSuccessMessage = '';
    this.actionErrorMessage = '';
    this.processingId = bookingId;

    this.bookingService.completePayment(bookingId).subscribe({
      next: (res) => {
        this.processingId = null;
        this.actionSuccessMessage = res.message;
        this.cdr.markForCheck();
        this.loadBookings();
      },
      error: (err) => {
        this.processingId = null;
        this.actionErrorMessage = err.error?.message || 'Errore durante il saldo della prenotazione.';
        this.cdr.markForCheck();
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
        this.cdr.markForCheck();
        this.loadBookings();
      },
      error: (err) => {
        this.actionErrorMessage = err.error?.message || 'Errore durante la cancellazione.';
        this.cdr.markForCheck();
      }
    });
  }

  canUseGuarantee(checkIn: string): boolean {
    const checkInDate = new Date(checkIn + 'T00:00:00');
    const deadline = new Date(checkInDate);
    deadline.setDate(deadline.getDate() - 7);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return deadline >= today;
  }

  getRemainingMinutes(createdAt: string): number {
    const created = new Date(createdAt).getTime();
    const expires = created + 10 * 60 * 1000;
    const diffMs = expires - Date.now();
    return Math.max(0, Math.ceil(diffMs / (60 * 1000)));
  }
}
