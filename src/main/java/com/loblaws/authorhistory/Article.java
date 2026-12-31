package com.loblaws.authorhistory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A record from the {@code articles} endpoint. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Article(
        @JsonProperty("title") String title,
        @JsonProperty("story_title") String storyTitle) {
}
