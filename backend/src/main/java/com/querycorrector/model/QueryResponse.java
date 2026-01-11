package com.querycorrector.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueryResponse {
    private boolean hasError;
    private String errorMessage;
    private String errorLine;
    private String correctedQuery;
}