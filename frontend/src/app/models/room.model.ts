export interface Room {
  id: number;
  nomeStanza: string;
  postiMinimi: number;
  postiLetto: number;
  prezzoPerNotte: number; // Prezzo a persona per notte
  descrizione?: string;
  imageUrl?: string;
  disponibile: boolean;
}

export interface RoomRequest {
  nomeStanza: string;
  postiMinimi: number;
  postiLetto: number;
  prezzoPerNotte: number;
  descrizione?: string;
  imageUrl?: string;
  disponibile?: boolean;
}

export interface DailyRate {
  id: number;
  roomId: number;
  data: string; // YYYY-MM-DD
  prezzo: number;
}

export interface DailyRateRangeRequest {
  startDate: string; // YYYY-MM-DD
  endDate: string;   // YYYY-MM-DD
  prezzo: number;
}

export interface PriceCalculationRequest {
  roomId: number;
  checkIn: string;
  checkOut: string;
  numeroOspiti: number;
}

export interface PriceCalculationResponse {
  roomId: number;
  roomName: string;
  checkIn: string;
  checkOut: string;
  numeroOspiti: number;
  numeroNotti: number;
  prezzoTotale: number;
}
