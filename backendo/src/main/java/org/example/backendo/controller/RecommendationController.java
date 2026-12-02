package org.example.backendo.controller;

import jakarta.validation.Valid;
import org.example.backendo.dto.recommendation.RecommendationRequest;
import org.example.backendo.dto.recommendation.RecommendationResponse;
import org.example.backendo.model.Recommendation;
import org.example.backendo.service.RecommendationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public ResponseEntity<List<RecommendationResponse>> getAll(
            @RequestParam(name = "categoria", required = false) String categoria) {
        List<Recommendation> list = (categoria != null && !categoria.isBlank())
                ? recommendationService.getRecommendationsByCategoria(categoria)
                : recommendationService.getAllRecommendations();

        List<RecommendationResponse> response = list.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecommendationResponse> create(@Valid @RequestBody RecommendationRequest request) {
        Recommendation saved = recommendationService.createRecommendation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RecommendationResponse> update(@PathVariable Long id,
                                                         @Valid @RequestBody RecommendationRequest request) {
        Recommendation updated = recommendationService.updateRecommendation(id, request);
        return ResponseEntity.ok(mapToResponse(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        recommendationService.deleteRecommendation(id);
        return ResponseEntity.noContent().build();
    }

    private RecommendationResponse mapToResponse(Recommendation rec) {
        return RecommendationResponse.builder()
                .id(rec.getId())
                .titolo(rec.getTitolo())
                .categoria(rec.getCategoria())
                .descrizione(rec.getDescrizione())
                .link(rec.getLink())
                .imageUrl(rec.getImageUrl())
                .scontoConvenzione(rec.getScontoConvenzione())
                .build();
    }
}
