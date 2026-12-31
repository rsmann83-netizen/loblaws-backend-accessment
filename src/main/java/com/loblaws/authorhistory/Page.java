package com.loblaws.authorhistory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** One page of an upstream response. Only the fields the service needs are mapped. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Page<T>(
        @JsonProperty("total_pages") int totalPages,
        @JsonProperty("data") List<T> data) {

    public Page {
        data = data == null ? List.of() : data;
    }
}
