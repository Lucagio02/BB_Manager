import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { RoomService } from '../../services/room.service';
import { BookingService } from '../../services/booking.service';
import { AuthService } from '../../services/auth.service';
import { PriceCalculationResponse, Room } from '../../models/room.model';
import { BookingGuest } from '../../models/booking.model';

@Component({
  selector: 'app-rooms',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './rooms.component.html',
  styleUrl: './rooms.component.css'
})
export class RoomsComponent implements OnInit {
  private roomService = inject(RoomService);
  private bookingService = inject(BookingService);
  authService = inject(AuthService);
  private router = inject(Router);
  private cdr = inject(ChangeDetectorRef);

  rooms: Room[] = [];
  loading = true;
  errorMessage = '';
  successMessage = '';

  // Modale per preventivo / prenotazione
  selectedRoom: Room | null = null;
  checkIn = '';
  checkOut = '';
  numeroOspiti = 2;
  ospitiAggiuntivi: BookingGuest[] = [];

  calculating = false;
  calculationResult: PriceCalculationResponse | null = null;
  calculationError = '';

  bookingLoading = false;
  bookingError = '';

  ngOnInit(): void {
    this.loadRooms();
    // Imposta date di default: domani e dopodomani
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    const dayAfter = new Date();
    dayAfter.setDate(dayAfter.getDate() + 3);

    this.checkIn = tomorrow.toISOString().split('T')[0];
    this.checkOut = dayAfter.toISOString().split('T')[0];
  }

  loadRooms(): void {
    this.loading = true;
    this.roomService.getAllRooms().subscribe({
      next: (data) => {
        this.rooms = data;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = 'Impossibile caricare le stanze: ' + (err.error?.message || err.message);
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  openBookingModal(room: Room): void {
    this.selectedRoom = room;
    this.numeroOspiti = room.postiMinimi || 1;
    this.calculationResult = null;
    this.calculationError = '';
    this.bookingError = '';
    this.syncExtraGuestsArray();
  }

  syncExtraGuestsArray(): void {
    const needed = Math.max(0, Number(this.numeroOspiti) - 1);
    while (this.ospitiAggiuntivi.length < needed) {
      this.ospitiAggiuntivi.push({ nome: '', cognome: '' });
    }
    if (this.ospitiAggiuntivi.length > needed) {
      this.ospitiAggiuntivi = this.ospitiAggiuntivi.slice(0, needed);
    }
  }

  resolveImageUrl(url?: string): string {
    if (!url) return '';
    return url.startsWith('/uploads/') ? `http://localhost:8080${url}` : url;
  }

  getGuestOptions(room: Room): number[] {
    const min = room.postiMinimi || 1;
    const max = room.postiLetto || 1;
    const options: number[] = [];
    for (let i = min; i <= max; i++) {
      options.push(i);
    }
    return options;
  }

  closeBookingModal(): void {
    this.selectedRoom = null;
    this.calculationResult = null;
  }

  onCalculatePrice(): void {
    if (!this.selectedRoom) return;

    if (!this.checkIn || !this.checkOut) {
      this.calculationError = 'Seleziona entrambe le date di check-in e check-out';
      return;
    }

    if (this.checkIn >= this.checkOut) {
      this.calculationError = 'Il check-out deve essere successivo al check-in';
      return;
    }

    const min = this.selectedRoom.postiMinimi || 1;
    const max = this.selectedRoom.postiLetto;
    if (this.numeroOspiti < min || this.numeroOspiti > max) {
      this.calculationError = `Il numero di ospiti per questa camera deve essere compreso tra ${min} e ${max} persone`;
      return;
    }

    this.calculating = true;
    this.calculationError = '';

    this.roomService.calculatePrice({
      roomId: this.selectedRoom.id,
      checkIn: this.checkIn,
      checkOut: this.checkOut,
      numeroOspiti: this.numeroOspiti
    }).subscribe({
      next: (res) => {
        this.calculating = false;
        this.calculationResult = res;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.calculating = false;
        this.calculationError = err.error?.message || 'Errore durante il calcolo del preventivo';
        this.cdr.markForCheck();
      }
    });
  }

  onConfirmHold(): void {
    if (!this.authService.isAuthenticated()) {
      this.router.navigate(['/login']);
      return;
    }

    if (!this.selectedRoom) return;

    this.bookingLoading = true;
    this.bookingError = '';

    const validExtraGuests = this.ospitiAggiuntivi
      .map((g) => ({ nome: g.nome.trim(), cognome: g.cognome.trim() }))
      .filter((g) => g.nome.length > 0 && g.cognome.length > 0);

    this.bookingService.createBooking({
      roomId: this.selectedRoom.id,
      checkIn: this.checkIn,
      checkOut: this.checkOut,
      numeroOspiti: Number(this.numeroOspiti),
      ospitiAggiuntivi: validExtraGuests.length > 0 ? validExtraGuests : undefined
    }).subscribe({
      next: (booking) => {
        this.bookingLoading = false;
        this.closeBookingModal();
        this.cdr.markForCheck();
        this.router.navigate(['/my-bookings']);
      },
      error: (err) => {
        this.bookingLoading = false;
        this.bookingError = err.error?.message || 'Errore durante la prenotazione: la stanza potrebbe essere già occupata';
        this.cdr.markForCheck();
      }
    });
  }
}
