package com.loblaws.authorhistory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** A record from the {@code article_users} endpoint. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record User(@JsonProperty("about") String about) {
}
