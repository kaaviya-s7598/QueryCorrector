package com.querycorrector.controller;

import com.querycorrector.model.QueryRequest;
import com.querycorrector.model.QueryResponse;
import com.querycorrector.service.QueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class QueryController {

    @Autowired
    private QueryService queryService;

    @PostMapping("/check-query")
    public ResponseEntity<QueryResponse> checkQuery(@RequestBody QueryRequest request) {
        try {
            if (request.getQuery() == null || request.getQuery().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                    QueryResponse.builder()
                        .hasError(true)
                        .errorMessage("Query cannot be empty")
                        .errorLine("N/A")
                        .correctedQuery("")
                        .build()
                );
            }

            if (request.getQueryType() == null || 
                (!request.getQueryType().equalsIgnoreCase("SQL") && 
                 !request.getQueryType().equalsIgnoreCase("MONGODB"))) {
                return ResponseEntity.badRequest().body(
                    QueryResponse.builder()
                        .hasError(true)
                        .errorMessage("Query type must be 'SQL' or 'MONGODB'")
                        .errorLine("N/A")
                        .correctedQuery("")
                        .build()
                );
            }

            QueryResponse response = queryService.validateAndCorrect(request);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                QueryResponse.builder()
                    .hasError(true)
                    .errorMessage("Internal server error: " + e.getMessage())
                    .errorLine("N/A")
                    .correctedQuery("")
                    .build()
            );
        }
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("QueryCorrector API is running ✅");
    }
}