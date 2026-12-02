import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RecommendationService } from '../../services/recommendation.service';
import { Recommendation } from '../../models/recommendation.model';

@Component({
  selector: 'app-recommendations',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './recommendations.component.html',
  styleUrl: './recommendations.component.css'
})
export class RecommendationsComponent implements OnInit {
  private recommendationService = inject(RecommendationService);

  recommendations: Recommendation[] = [];
  categories: string[] = ['TUTTI', 'Ristorazione', 'Spiagge', 'Noleggio & Tour', 'Esperienze'];
  selectedCategory = 'TUTTI';

  loading = true;
  errorMessage = '';

  ngOnInit(): void {
    this.loadRecommendations();
  }

  loadRecommendations(): void {
    this.loading = true;
    this.recommendationService.getAll(this.selectedCategory).subscribe({
      next: (data) => {
        this.recommendations = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = 'Errore durante il caricamento dei consigli: ' + err.message;
        this.loading = false;
      }
    });
  }

  filterByCategory(cat: string): void {
    this.selectedCategory = cat;
    this.loadRecommendations();
  }
}
