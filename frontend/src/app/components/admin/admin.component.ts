import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../../services/admin.service';
import { RoomService } from '../../services/room.service';
import { RecommendationService } from '../../services/recommendation.service';
import { Room, RoomRequest } from '../../models/room.model';
import { Booking } from '../../models/booking.model';
import { Recommendation, RecommendationRequest } from '../../models/recommendation.model';

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css'
})
export class AdminComponent implements OnInit {
  private adminService = inject(AdminService);
  private roomService = inject(RoomService);
  private recommendationService = inject(RecommendationService);
  private cdr = inject(ChangeDetectorRef);

  activeTab: 'rooms' | 'rates' | 'bookings' | 'recommendations' = 'rooms';

  // Dati
  rooms: Room[] = [];
  bookings: Booking[] = [];
  recommendations: Recommendation[] = [];
  selectedStatusFilter = 'TUTTI';

  loading = false;
  successMessage = '';
  errorMessage = '';

  // Form Stanza (con postiMinimi e imageUrl)
  showRoomModal = false;
  editingRoomId: number | null = null;
  roomForm: RoomRequest = {
    nomeStanza: '',
    postiMinimi: 1,
    postiLetto: 2,
    prezzoPerNotte: 40.0,
    descrizione: '',
    imageUrl: '',
    disponibile: true
  };

  // Form Tariffe Calendario
  selectedRoomForRates: number | null = null;
  ratesStartDate = '';
  ratesEndDate = '';
  ratesPrice = 50.0;

  // Form Consigli & Partner
  showRecModal = false;
  editingRecId: number | null = null;
  recForm: RecommendationRequest = {
    titolo: '',
    categoria: 'Ristorazione',
    descrizione: '',
    link: '',
    imageUrl: '',
    scontoConvenzione: ''
  };
  recCategories = ['Ristorazione', 'Spiagge', 'Noleggio & Tour', 'Esperienze', 'Altro'];

  // Upload immagine e vista prenotazioni per singola stanza
  uploadingImage = false;
  showRoomBookingsModal = false;
  selectedRoomForBookings: Room | null = null;
  roomBookingsList: Booking[] = [];
  loadingRoomBookings = false;

  ngOnInit(): void {
    this.loadRooms();
    this.loadBookings();
    this.loadRecommendations();

    const today = new Date().toISOString().split('T')[0];
    this.ratesStartDate = today;
    this.ratesEndDate = today;
  }

  loadRooms(): void {
    this.roomService.getAllRooms().subscribe({
      next: (data) => {
        this.rooms = data;
        if (data.length > 0 && !this.selectedRoomForRates) {
          this.selectedRoomForRates = data[0].id;
        }
        this.cdr.markForCheck();
      },
      error: (err) => this.showError('Errore caricamento stanze: ' + err.message)
    });
  }

  loadBookings(): void {
    this.adminService.getAllBookings(this.selectedStatusFilter).subscribe({
      next: (data) => {
        this.bookings = data;
        this.cdr.markForCheck();
      },
      error: (err) => this.showError('Errore caricamento prenotazioni: ' + err.message)
    });
  }

  loadRecommendations(): void {
    this.recommendationService.getAll().subscribe({
      next: (data) => {
        this.recommendations = data;
        this.cdr.markForCheck();
      },
      error: (err) => this.showError('Errore caricamento consigli: ' + err.message)
    });
  }

  // --- AZIONI STANZE ---
  openAddRoomModal(): void {
    this.editingRoomId = null;
    this.roomForm = {
      nomeStanza: '',
      postiMinimi: 1,
      postiLetto: 2,
      prezzoPerNotte: 40.0,
      descrizione: '',
      imageUrl: '',
      disponibile: true
    };
    this.showRoomModal = true;
  }

  openEditRoomModal(room: Room): void {
    this.editingRoomId = room.id;
    this.roomForm = {
      nomeStanza: room.nomeStanza,
      postiMinimi: room.postiMinimi || 1,
      postiLetto: room.postiLetto,
      prezzoPerNotte: room.prezzoPerNotte,
      descrizione: room.descrizione || '',
      imageUrl: room.imageUrl || '',
      disponibile: room.disponibile
    };
    this.showRoomModal = true;
  }

  saveRoom(): void {
    if (!this.roomForm.nomeStanza || !this.roomForm.prezzoPerNotte) {
      this.showError('Compila i campi obbligatori (Nome e Prezzo)');
      return;
    }

    if (this.roomForm.postiMinimi < 1 || this.roomForm.postiMinimi > this.roomForm.postiLetto) {
      this.showError('I posti minimi devono essere almeno 1 e non superiori ai posti letto massimi');
      return;
    }

    if (this.editingRoomId) {
      this.adminService.updateRoom(this.editingRoomId, this.roomForm).subscribe({
        next: () => {
          this.showSuccess('Stanza aggiornata con successo!');
          this.showRoomModal = false;
          this.loadRooms();
        },
        error: (err) => this.showError(err.error?.message || 'Errore modifica stanza')
      });
    } else {
      this.adminService.createRoom(this.roomForm).subscribe({
        next: () => {
          this.showSuccess('Nuova stanza creata con successo!');
          this.showRoomModal = false;
          this.loadRooms();
        },
        error: (err) => this.showError(err.error?.message || 'Errore creazione stanza')
      });
    }
  }

  deleteRoom(id: number): void {
    if (!confirm('Sei sicuro di voler eliminare questa stanza?')) return;

    this.adminService.deleteRoom(id).subscribe({
      next: () => {
        this.showSuccess('Stanza eliminata con successo!');
        this.loadRooms();
      },
      error: (err) => this.showError(err.error?.message || 'Impossibile eliminare stanza')
    });
  }

  resolveImageUrl(url?: string): string {
    if (!url) return '';
    return url.startsWith('/uploads/') ? `http://localhost:8080${url}` : url;
  }

  onImageFileSelected(event: Event, target: 'room' | 'rec'): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;

    this.uploadingImage = true;
    this.cdr.markForCheck();

    this.adminService.uploadImage(file).subscribe({
      next: (res) => {
        if (target === 'room') {
          this.roomForm.imageUrl = res.imageUrl;
        } else {
          this.recForm.imageUrl = res.imageUrl;
        }
        this.uploadingImage = false;
        this.showSuccess('Immagine caricata con successo!');
      },
      error: (err) => {
        this.uploadingImage = false;
        this.showError(err.error?.message || 'Errore durante il caricamento dell\'immagine');
      }
    });
  }

  openRoomBookingsModal(room: Room): void {
    this.selectedRoomForBookings = room;
    this.roomBookingsList = [];
    this.loadingRoomBookings = true;
    this.showRoomBookingsModal = true;
    this.cdr.markForCheck();

    this.adminService.getBookingsByRoom(room.id).subscribe({
      next: (data) => {
        this.roomBookingsList = data;
        this.loadingRoomBookings = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.loadingRoomBookings = false;
        this.showError('Errore nel caricamento prenotazioni della stanza: ' + err.message);
      }
    });
  }

  // --- AZIONI TARIFFE CALENDARIO ---
  saveRatesRange(): void {
    if (!this.selectedRoomForRates || !this.ratesStartDate || !this.ratesEndDate || !this.ratesPrice) {
      this.showError('Compila tutti i campi per impostare le tariffe');
      return;
    }

    if (this.ratesStartDate > this.ratesEndDate) {
      this.showError('La data di inizio non può essere successiva alla data di fine');
      return;
    }

    this.adminService.setDailyRatesRange(this.selectedRoomForRates, {
      startDate: this.ratesStartDate,
      endDate: this.ratesEndDate,
      prezzo: this.ratesPrice
    }).subscribe({
      next: (rates) => {
        this.showSuccess(`Impostate con successo ${rates.length} tariffe giornaliere personalizzate!`);
      },
      error: (err) => this.showError(err.error?.message || 'Errore salvataggio tariffe')
    });
  }

  // --- AZIONI CONSIGLI & PARTNER ---
  openAddRecModal(): void {
    this.editingRecId = null;
    this.recForm = {
      titolo: '',
      categoria: 'Ristorazione',
      descrizione: '',
      link: '',
      imageUrl: '',
      scontoConvenzione: ''
    };
    this.showRecModal = true;
  }

  openEditRecModal(rec: Recommendation): void {
    this.editingRecId = rec.id;
    this.recForm = {
      titolo: rec.titolo,
      categoria: rec.categoria,
      descrizione: rec.descrizione,
      link: rec.link || '',
      imageUrl: rec.imageUrl || '',
      scontoConvenzione: rec.scontoConvenzione || ''
    };
    this.showRecModal = true;
  }

  saveRecommendation(): void {
    if (!this.recForm.titolo || !this.recForm.categoria || !this.recForm.descrizione) {
      this.showError('Titolo, categoria e descrizione sono obbligatori');
      return;
    }

    if (this.editingRecId) {
      this.recommendationService.update(this.editingRecId, this.recForm).subscribe({
        next: () => {
          this.showSuccess('Convenzione / Consiglio aggiornato con successo!');
          this.showRecModal = false;
          this.loadRecommendations();
        },
        error: (err) => this.showError(err.error?.message || 'Errore modifica convenzione')
      });
    } else {
      this.recommendationService.create(this.recForm).subscribe({
        next: () => {
          this.showSuccess('Nuovo consiglio / convenzione inserito!');
          this.showRecModal = false;
          this.loadRecommendations();
        },
        error: (err) => this.showError(err.error?.message || 'Errore creazione convenzione')
      });
    }
  }

  deleteRecommendation(id: number): void {
    if (!confirm('Sei sicuro di voler eliminare questa convenzione?')) return;

    this.recommendationService.delete(id).subscribe({
      next: () => {
        this.showSuccess('Convenzione eliminata con successo!');
        this.loadRecommendations();
      },
      error: (err) => this.showError(err.error?.message || 'Impossibile eliminare convenzione')
    });
  }

  private showSuccess(msg: string): void {
    this.successMessage = msg;
    this.errorMessage = '';
    this.cdr.markForCheck();
    setTimeout(() => {
      this.successMessage = '';
      this.cdr.markForCheck();
    }, 5000);
  }

  private showError(msg: string): void {
    this.errorMessage = msg;
    this.successMessage = '';
    this.cdr.markForCheck();
    setTimeout(() => {
      this.errorMessage = '';
      this.cdr.markForCheck();
    }, 6000);
  }
}
