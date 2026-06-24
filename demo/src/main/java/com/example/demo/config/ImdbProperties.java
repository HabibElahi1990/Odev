package com.example.demo.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "imdb")
public class ImdbProperties {

    private String datasetBaseUrl = "https://datasets.imdbws.com";
    private String localDatasetPath = "";
    private boolean importOnStartup = false;
}
