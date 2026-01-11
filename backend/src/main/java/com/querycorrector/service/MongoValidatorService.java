package com.querycorrector.service;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.querycorrector.model.QueryResponse;
import com.querycorrector.util.QueryFormatter;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MongoValidatorService {

    private final Gson gson = new Gson();
    
    private static final Pattern MONGO_COMMAND_PATTERN = 
        Pattern.compile("db\\.(\\w+)\\.(find|findOne|insertOne|insertMany|updateOne|updateMany|deleteOne|deleteMany|aggregate|countDocuments)\\((.*)\\)", 
                       Pattern.CASE_INSENSITIVE);

    public QueryResponse validate(String query) {
        try {
            String cleanQuery = query.trim();
            
            Matcher matcher = MONGO_COMMAND_PATTERN.matcher(cleanQuery);
            
            if (!matcher.find()) {
                return QueryResponse.builder()
                    .hasError(true)
                    .errorMessage("Invalid MongoDB query format. MongoDB queries should follow this pattern:\n" +
                                "db.collectionName.method(parameters)\n\n" +
                                "Examples:\n" +
                                "• db.users.find({ age: { $gt: 18 } })\n" +
                                "• db.products.insertOne({ name: 'Laptop', price: 999 })\n" +
                                "• db.orders.updateOne({ id: 1 }, { $set: { status: 'shipped' } })")
                    .errorLine("Entire query: " + cleanQuery.substring(0, Math.min(cleanQuery.length(), 50)) + "...")
                    .correctedQuery(attemptMongoCorrection(cleanQuery))
                    .build();
            }
            
            String collection = matcher.group(1);
            String method = matcher.group(2);
            String params = matcher.group(3).trim();
            
            ValidationResult result = validateMongoParams(params, method);
            
            if (result.isValid()) {
                return QueryResponse.builder()
                    .hasError(false)
                    .errorMessage("Query is valid! No syntax errors found.")
                    .errorLine("N/A")
                    .correctedQuery(QueryFormatter.formatMongo(cleanQuery))
                    .build();
            } else {
                return QueryResponse.builder()
                    .hasError(true)
                    .errorMessage(result.getErrorMessage())
                    .errorLine(result.getErrorLine())
                    .correctedQuery(result.getCorrectedQuery())
                    .build();
            }
            
        } catch (Exception e) {
            return QueryResponse.builder()
                .hasError(true)
                .errorMessage("Error validating MongoDB query: " + e.getMessage())
                .errorLine("N/A")
                .correctedQuery(attemptMongoCorrection(query))
                .build();
        }
    }

    private ValidationResult validateMongoParams(String params, String method) {
        if (params.isEmpty() || params.equals("{}")) {
            if (method.toLowerCase().contains("find")) {
                return new ValidationResult(true, "", "", "");
            } else {
                return new ValidationResult(false, 
                    method + " requires parameters. For example:\n" +
                    "• insertOne({ name: 'John', age: 30 })\n" +
                    "• updateOne({ id: 1 }, { $set: { status: 'active' } })\n" +
                    "• deleteOne({ id: 1 })",
                    "Empty parameters",
                    "");
            }
        }
        
        if (!areBracesBalanced(params)) {
            return new ValidationResult(false,
                "Unbalanced curly braces { }. Every opening brace { must have a closing brace }.\n\n" +
                "MongoDB queries use JSON format, which requires proper nesting:\n" +
                "{ field: value } ← Simple query\n" +
                "{ field: { $operator: value } } ← Query with operator\n" +
                "{ field1: value1, field2: value2 } ← Multiple fields",
                "Check brace balance in: " + params.substring(0, Math.min(params.length(), 50)),
                fixBraces(params));
        }
        
        try {
            if (method.toLowerCase().contains("update")) {
                return validateUpdateParams(params);
            } else {
                JsonParser.parseString(params);
                return new ValidationResult(true, "", "", QueryFormatter.formatMongo("db.collection." + method + "(" + params + ")"));
            }
        } catch (JsonSyntaxException e) {
            return new ValidationResult(false,
                "Invalid JSON syntax. Common issues:\n" +
                "• Missing quotes around string values: use \"value\" not value\n" +
                "• Missing commas between fields\n" +
                "• Using single quotes instead of double quotes\n" +
                "• Trailing commas (remove comma after last item)\n\n" +
                "Error details: " + e.getMessage(),
                "Near: " + params.substring(0, Math.min(params.length(), 50)),
                attemptJsonFix(params));
        }
    }

    private ValidationResult validateUpdateParams(String params) {
        try {
            String[] parts = splitUpdateParams(params);
            
            if (parts.length < 2) {
                return new ValidationResult(false,
                    "Update operations require two parameters:\n" +
                    "1. Filter document: { field: value }\n" +
                    "2. Update document: { $set: { field: newValue } }\n\n" +
                    "Example: db.users.updateOne({ id: 1 }, { $set: { name: 'John' } })",
                    "Missing update parameters",
                    "");
            }
            
            JsonParser.parseString(parts[0]);
            JsonParser.parseString(parts[1]);
            
            return new ValidationResult(true, "", "", "");
            
        } catch (JsonSyntaxException e) {
            return new ValidationResult(false,
                "Invalid JSON in update operation: " + e.getMessage(),
                params,
                attemptJsonFix(params));
        }
    }

    private String[] splitUpdateParams(String params) {
        int braceCount = 0;
        int splitIndex = -1;
        
        for (int i = 0; i < params.length(); i++) {
            char c = params.charAt(i);
            if (c == '{') braceCount++;
            if (c == '}') braceCount--;
            
            if (braceCount == 0 && c == ',' && splitIndex == -1) {
                splitIndex = i;
                break;
            }
        }
        
        if (splitIndex > 0) {
            return new String[]{
                params.substring(0, splitIndex).trim(),
                params.substring(splitIndex + 1).trim()
            };
        }
        
        return new String[]{ params };
    }

    private boolean areBracesBalanced(String params) {
        int count = 0;
        for (char c : params.toCharArray()) {
            if (c == '{') count++;
            if (c == '}') count--;
            if (count < 0) return false;
        }
        return count == 0;
    }

    private String fixBraces(String params) {
        int openCount = 0;
        int closeCount = 0;
        
        for (char c : params.toCharArray()) {
            if (c == '{') openCount++;
            if (c == '}') closeCount++;
        }
        
        if (openCount > closeCount) {
            return params + "}".repeat(openCount - closeCount);
        } else if (closeCount > openCount) {
            return "{".repeat(closeCount - openCount) + params;
        }
        
        return params;
    }

    private String attemptJsonFix(String params) {
        String fixed = params;
        fixed = fixed.replaceAll("(\\w+)\\s*:", "\"$1\":");
        fixed = fixed.replaceAll("}\\s*{", "}, {");
        return QueryFormatter.formatMongo("db.collection.method(" + fixed + ")");
    }

    private String attemptMongoCorrection(String query) {
        String corrected = query.trim();
        
        if (!corrected.startsWith("db.")) {
            corrected = "db.collection." + corrected;
        }
        
        if (!corrected.contains("(")) {
            corrected += "({})";
        }
        
        return QueryFormatter.formatMongo(corrected);
    }

    private static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;
        private final String errorLine;
        private final String correctedQuery;

        public ValidationResult(boolean valid, String errorMessage, String errorLine, String correctedQuery) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.errorLine = errorLine;
            this.correctedQuery = correctedQuery;
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
        public String getErrorLine() { return errorLine; }
        public String getCorrectedQuery() { return correctedQuery; }
    }
}