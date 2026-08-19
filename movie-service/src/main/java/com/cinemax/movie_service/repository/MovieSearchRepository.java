package com.cinemax.movie_service.repository;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import com.cinemax.movie_service.entity.MovieDocument;

// ─── Elasticsearch repository ────────────────────────────────────────────────

public interface MovieSearchRepository extends ElasticsearchRepository<MovieDocument, String> {
    // All heavy search queries go through MovieSearchService using the ES client directly
}
