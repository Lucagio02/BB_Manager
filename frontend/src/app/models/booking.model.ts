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
  stato: 'IN_ATTESA' | 'CONFERMATA' | 'SCADUTA' | 'CANCELLATA';
  createdAt: string;
}

export interface BookingCreateRequest {
  roomId: number;
  checkIn: string;
  checkOut: string;
  numeroOspiti: number;
}
