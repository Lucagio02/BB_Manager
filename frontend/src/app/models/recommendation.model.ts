export interface Recommendation {
  id: number;
  titolo: string;
  categoria: string;
  descrizione?: string;
  link?: string;
  imageUrl?: string;
  scontoConvenzione?: string;
}

export interface RecommendationRequest {
  titolo: string;
  categoria: string;
  descrizione?: string;
  link?: string;
  imageUrl?: string;
  scontoConvenzione?: string;
}
