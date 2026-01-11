package com.querycorrector.service;

import com.querycorrector.model.QueryRequest;
import com.querycorrector.model.QueryResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class QueryService {

    @Autowired
    private SqlValidatorService sqlValidatorService;

    @Autowired
    private MongoValidatorService mongoValidatorService;

    public QueryResponse validateAndCorrect(QueryRequest request) {
        String queryType = request.getQueryType().toUpperCase();
        
        switch (queryType) {
            case "SQL":
                return sqlValidatorService.validate(request.getQuery());
                
            case "MONGODB":
                return mongoValidatorService.validate(request.getQuery());
                
            default:
                return QueryResponse.builder()
                    .hasError(true)
                    .errorMessage("Unsupported query type: " + queryType)
                    .errorLine("N/A")
                    .correctedQuery("")
                    .build();
        }
    }
}