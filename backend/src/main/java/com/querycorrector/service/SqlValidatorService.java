package com.querycorrector.service;

import com.querycorrector.model.QueryResponse;
import com.querycorrector.util.QueryFormatter;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import org.springframework.stereotype.Service;

@Service
public class SqlValidatorService {

    public QueryResponse validate(String query) {
        try {
            String cleanQuery = query.trim();
            
            if (!cleanQuery.endsWith(";")) {
                String correctedQuery = cleanQuery + ";";
                return QueryResponse.builder()
                    .hasError(true)
                    .errorMessage("Missing semicolon (;) at the end of the SQL statement. " +
                                "Every SQL statement should end with a semicolon.")
                    .errorLine("End of query: " + cleanQuery.substring(Math.max(0, cleanQuery.length() - 30)))
                    .correctedQuery(QueryFormatter.formatSql(correctedQuery))
                    .build();
            }
            
            Statement statement = CCJSqlParserUtil.parse(cleanQuery);
            
            return QueryResponse.builder()
                .hasError(false)
                .errorMessage("Query is valid! No syntax errors found.")
                .errorLine("N/A")
                .correctedQuery(QueryFormatter.formatSql(cleanQuery))
                .build();
                
        } catch (JSQLParserException e) {
            return analyzeSqlError(query, e);
        } catch (Exception e) {
            return QueryResponse.builder()
                .hasError(true)
                .errorMessage("Unexpected error: " + e.getMessage())
                .errorLine("N/A")
                .correctedQuery("")
                .build();
        }
    }

    private QueryResponse analyzeSqlError(String query, JSQLParserException e) {
        String errorMessage = e.getMessage();
        String correctedQuery = query.trim();
        
        if (!correctedQuery.endsWith(";")) {
            correctedQuery += ";";
        }
        
        if (errorMessage.contains("Encountered unexpected token") || 
            errorMessage.contains("Encountered \"<EOF>\"")) {
            
            return QueryResponse.builder()
                .hasError(true)
                .errorMessage("SQL syntax error detected. Common issues:\n" +
                            "• Check for typos in SQL keywords (SELECT, FROM, WHERE, etc.)\n" +
                            "• Ensure proper use of commas between column names\n" +
                            "• Verify that table and column names are spelled correctly\n" +
                            "• Make sure you're using proper SQL operators (=, >, <, LIKE, etc.)")
                .errorLine(extractErrorLine(query, e))
                .correctedQuery(QueryFormatter.formatSql(correctedQuery))
                .build();
        }
        
        if (errorMessage.contains("table") || errorMessage.contains("TABLE")) {
            return QueryResponse.builder()
                .hasError(true)
                .errorMessage("Table name error detected. Please check:\n" +
                            "• Table name is spelled correctly\n" +
                            "• Table name comes after the FROM keyword\n" +
                            "• If using multiple tables, they're properly joined")
                .errorLine(extractErrorLine(query, e))
                .correctedQuery(QueryFormatter.formatSql(correctedQuery))
                .build();
        }
        
        if (errorMessage.contains("column") || errorMessage.contains("COLUMN")) {
            return QueryResponse.builder()
                .hasError(true)
                .errorMessage("Column name error detected. Please verify:\n" +
                            "• Column names are spelled correctly\n" +
                            "• Columns are separated by commas in SELECT statements\n" +
                            "• Column names exist in the specified table")
                .errorLine(extractErrorLine(query, e))
                .correctedQuery(QueryFormatter.formatSql(correctedQuery))
                .build();
        }
        
        return QueryResponse.builder()
            .hasError(true)
            .errorMessage("SQL syntax error: " + errorMessage + "\n\n" +
                        "💡 Tips:\n" +
                        "• Check spelling of SQL keywords\n" +
                        "• Ensure proper clause order: SELECT → FROM → WHERE → GROUP BY → HAVING → ORDER BY\n" +
                        "• Verify parentheses are balanced\n" +
                        "• Check for missing commas or quotes")
            .errorLine(extractErrorLine(query, e))
            .correctedQuery(QueryFormatter.formatSql(correctedQuery))
            .build();
    }

    private String extractErrorLine(String query, JSQLParserException e) {
        try {
            String errorMsg = e.getMessage();
            if (errorMsg.contains("line")) {
                return errorMsg.substring(0, Math.min(errorMsg.length(), 100));
            }
            
            String[] lines = query.split("\n");
            if (lines.length > 0) {
                return "Near: " + lines[lines.length - 1].trim();
            }
        } catch (Exception ex) {
            // Ignore extraction errors
        }
        return "Unable to pinpoint exact location";
    }
}