package com.cinemax.movie_service.entity;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.MultiField;
import org.springframework.data.elasticsearch.annotations.Setting;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Elasticsearch document for full-text movie search.
 * Synced from the PostgreSQL Movie entity via MovieSyncService.
 */
@Document(indexName = "movies")
@Setting(settingPath = "elasticsearch/movies-settings.json")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class MovieDocument {

    @Id
    private String id;               // String form of Movie UUID

    @MultiField(
        mainField  = @Field(type = FieldType.Text, analyzer = "standard"),
        otherFields = @InnerField(suffix = "keyword", type = FieldType.Keyword)
    )
    private String title;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String description;

    @Field(type = FieldType.Keyword)
    private List<String> genres;

    @Field(type = FieldType.Keyword)
    private List<String> languages;

    @Field(type = FieldType.Keyword)
    private String certificate;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Date, format = DateFormat.year_month_day)
    private LocalDate releaseDate;

    @Field(type = FieldType.Double)
    private Double imdbRating;

    @Field(type = FieldType.Text)
    private String castMembers;       // space-joined for search

    @Field(type = FieldType.Keyword)
    private String posterUrl;

    @Field(type = FieldType.Integer)
    private Integer durationMinutes;
}
