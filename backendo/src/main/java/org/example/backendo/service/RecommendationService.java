package org.example.backendo.service;

import org.example.backendo.dto.recommendation.RecommendationRequest;
import org.example.backendo.model.Recommendation;
import org.example.backendo.repository.RecommendationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecommendationService {

    private final RecommendationRepository recommendationRepository;

    public RecommendationService(RecommendationRepository recommendationRepository) {
        this.recommendationRepository = recommendationRepository;
    }

    public List<Recommendation> getAllRecommendations() {
        return recommendationRepository.findAll();
    }

    public List<Recommendation> getRecommendationsByCategoria(String categoria) {
        if (categoria == null || categoria.isBlank() || categoria.equalsIgnoreCase("TUTTI")) {
            return recommendationRepository.findAll();
        }
        return recommendationRepository.findByCategoriaIgnoreCase(categoria);
    }

    @Transactional
    public Recommendation createRecommendation(RecommendationRequest request) {
        Recommendation rec = Recommendation.builder()
                .titolo(request.getTitolo())
                .categoria(request.getCategoria())
                .descrizione(request.getDescrizione())
                .link(request.getLink())
                .imageUrl(request.getImageUrl())
                .scontoConvenzione(request.getScontoConvenzione())
                .build();
        return recommendationRepository.save(rec);
    }

    @Transactional
    public Recommendation updateRecommendation(Long id, RecommendationRequest request) {
        Recommendation rec = recommendationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Consiglio/Partner non trovato con ID: " + id));

        rec.setTitolo(request.getTitolo());
        rec.setCategoria(request.getCategoria());
        rec.setDescrizione(request.getDescrizione());
        rec.setLink(request.getLink());
        rec.setImageUrl(request.getImageUrl());
        rec.setScontoConvenzione(request.getScontoConvenzione());

        return recommendationRepository.save(rec);
    }

    @Transactional
    public void deleteRecommendation(Long id) {
        if (!recommendationRepository.existsById(id)) {
            throw new RuntimeException("Consiglio/Partner non trovato con ID: " + id);
        }
        recommendationRepository.deleteById(id);
    }
}
