export interface BookingGuest {
  nome: string;
  cognome: string;
}

export interface Booking {
  id: number;
  roomId: number;
  roomName: string;
  userId: number;
  userEmail: string;
  userName: string;
  checkIn: string;
  checkOut: string;
  numeroOspiti: number;
  prezzoTotale: number;
  stato: 'IN_ATTESA' | 'IN_ATTESA_GARANZIA' | 'CONFERMATA' | 'SCADUTA' | 'CANCELLATA';
  createdAt: string;
  metodoPagamento?: string;
  pagato?: boolean;
  scadenzaGaranzia?: string;
  promemoriaInviato?: boolean;
  ospitiAggiuntivi?: BookingGuest[];
}

export interface BookingCreateRequest {
  roomId: number;
  checkIn: string;
  checkOut: string;
  numeroOspiti: number;
  ospitiAggiuntivi?: BookingGuest[];
}

export interface PaymentCheckoutResponse {
  mode: 'STRIPE' | 'SIMULATED';
  sessionId: string;
  checkoutUrl?: string | null;
  message: string;
  booking: Booking;
}
