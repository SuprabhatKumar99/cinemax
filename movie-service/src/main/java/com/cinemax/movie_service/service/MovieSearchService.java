package com.cinemax.movie_service.service;

import java.io.IOException;
import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;

import com.cinemax.movie_service.dto.response.MovieSearchResponse;
import com.cinemax.movie_service.entity.Movie;
import com.cinemax.movie_service.entity.MovieDocument;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.util.NamedValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class MovieSearchService {

    private final ElasticsearchClient       esClient;
    private final ElasticsearchOperations   esOps;

    private static final String INDEX = "movies";

    // ------------------------------------------------------------------ //
    //  Sync: PostgreSQL → Elasticsearch
    // ------------------------------------------------------------------ //

    public void indexMovie(MovieDocument doc) {
        esOps.save(doc);
        log.info("Indexed movie in ES: id={}, title={}", doc.getId(), doc.getTitle());
    }

    public void deleteFromIndex(String movieId) {
        esOps.delete(movieId, MovieDocument.class);
    }

    // ------------------------------------------------------------------ //
    //  Search
    // ------------------------------------------------------------------ //

    /**
     * Multi-field search: matches title, description, cast, genres.
     * Boosted fields: title^3 > cast^2 > description.
     * Filtered by status = NOW_SHOWING when onlyNowShowing = true.
     */
    @Cacheable(value = "movie-search", key = "#query + '-' + #onlyNowShowing + '-' + #from + '-' + #size")
    public List<MovieSearchResponse> search(String query,
                                             boolean onlyNowShowing,
                                             int from,
                                             int size) {
        try {
            SearchResponse<MovieDocument> response = esClient.search(s -> {
                s.index(INDEX)
                 .from(from)
                 .size(size)
                 .query(q -> {
                     if (onlyNowShowing) {
                         return q.bool(b -> b
                             .must(buildMultiMatch(query))
                             .filter(f -> f.term(t -> t
                                 .field("status")
                                 .value(Movie.MovieStatus.NOW_SHOWING.name())))
                         );
                     }
                     return q.bool(b -> b.must(buildMultiMatch(query)));
                 })
                 .highlight(h -> h
                     .fields(new NamedValue<>("title", new HighlightField.Builder().build()))
                     .fields(new NamedValue<>("description", new HighlightField.Builder().build()))
                 );
                return s;
            }, MovieDocument.class);

            return response.hits().hits().stream()
                .map(Hit::source)
                .filter(doc -> doc != null)
                .map(this::toSearchResponse)
                .toList();

        } catch (IOException e) {
            log.error("Elasticsearch search failed for query: {}", query, e);
            throw new RuntimeException("Search service unavailable", e);
        }
    }

    /**
     * Autocomplete: prefix match on title.keyword for instant suggestions.
     */
    public List<String> autocomplete(String prefix, int size) {
        try {
            SearchResponse<MovieDocument> response = esClient.search(s -> s
                .index(INDEX)
                .size(size)
                .query(q -> q.matchPhrasePrefix(m -> m
                    .field("title")
                    .query(prefix)
                )),
                MovieDocument.class
            );

            return response.hits().hits().stream()
                .map(Hit::source)
                .filter(doc -> doc != null)
                .map(MovieDocument::getTitle)
                .distinct()
                .toList();

        } catch (IOException e) {
            log.error("Autocomplete failed for prefix: {}", prefix, e);
            return List.of();
        }
    }

    /**
     * Filter by genre + language — used for Browse page facets.
     */
    public List<MovieSearchResponse> filter(String genre, String language,
                                             String status, int from, int size) {
        try {
            SearchResponse<MovieDocument> response = esClient.search(s -> s
                .index(INDEX)
                .from(from)
                .size(size)
                .query(q -> q.bool(b -> {
                    if (genre    != null) b.filter(f -> f.term(t -> t.field("genres").value(genre)));
                    if (language != null) b.filter(f -> f.term(t -> t.field("languages").value(language)));
                    if (status   != null) b.filter(f -> f.term(t -> t.field("status").value(status)));
                    return b;
                }))
                .sort(so -> so.field(f -> f.field("imdbRating").order(
                    co.elastic.clients.elasticsearch._types.SortOrder.Desc))),
                MovieDocument.class
            );

            return response.hits().hits().stream()
                .map(Hit::source)
                .filter(doc -> doc != null)
                .map(this::toSearchResponse)
                .toList();

        } catch (IOException e) {
            log.error("Filter search failed", e);
            throw new RuntimeException("Search service unavailable", e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private Query buildMultiMatch(String queryText) {
        return Query.of(q -> q.multiMatch(m -> m
            .query(queryText)
            .fields("title^3", "castMembers^2", "description", "genres")
            .type(TextQueryType.BestFields)
            .fuzziness("AUTO")
        ));
    }

    private MovieSearchResponse toSearchResponse(MovieDocument doc) {
        return new MovieSearchResponse(
            doc.getId(),
            doc.getTitle(),
            doc.getGenres(),
            doc.getLanguages(),
            doc.getCertificate(),
            doc.getImdbRating(),
            doc.getPosterUrl(),
            doc.getStatus(),
            doc.getReleaseDate()
        );
    }
}
