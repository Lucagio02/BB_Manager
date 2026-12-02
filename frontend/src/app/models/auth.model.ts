export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  nome: string;
  cognome: string;
  email: string;
  password: string;
  role?: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  userId: number;
  email: string;
  nome: string;
  cognome: string;
  role: string;
}

export interface CurrentUser {
  userId: number;
  email: string;
  nome: string;
  cognome: string;
  role: string;
}
