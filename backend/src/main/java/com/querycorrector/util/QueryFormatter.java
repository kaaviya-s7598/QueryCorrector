package com.querycorrector.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;

public class QueryFormatter {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static String formatSql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return sql;
        }

        String formatted = sql.trim();

        String[] keywords = {
            "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET",
            "DELETE", "JOIN", "INNER", "LEFT", "RIGHT", "OUTER", "ON", "AND", "OR",
            "ORDER", "BY", "GROUP", "HAVING", "LIMIT", "OFFSET", "AS", "DISTINCT",
            "UNION", "CASE", "WHEN", "THEN", "ELSE", "END", "CREATE", "TABLE",
            "ALTER", "DROP", "INDEX", "VIEW", "PRIMARY", "KEY", "FOREIGN", "REFERENCES",
            "NOT", "NULL", "DEFAULT", "CHECK", "UNIQUE", "BETWEEN", "IN", "LIKE", "IS"
        };

        for (String keyword : keywords) {
            formatted = formatted.replaceAll("(?i)\\b" + keyword + "\\b", keyword);
        }

        formatted = formatted.replaceAll("(SELECT)", "\n$1");
        formatted = formatted.replaceAll("(FROM)", "\n$1");
        formatted = formatted.replaceAll("(WHERE)", "\n$1");
        formatted = formatted.replaceAll("(JOIN)", "\n$1");
        formatted = formatted.replaceAll("(ORDER BY)", "\n$1");
        formatted = formatted.replaceAll("(GROUP BY)", "\n$1");
        formatted = formatted.replaceAll("(HAVING)", "\n$1");
        formatted = formatted.replaceAll("(LIMIT)", "\n$1");

        return formatted.trim();
    }

    public static String formatMongo(String mongo) {
        if (mongo == null || mongo.trim().isEmpty()) {
            return mongo;
        }

        try {
            int startParen = mongo.indexOf('(');
            int endParen = mongo.lastIndexOf(')');

            if (startParen > 0 && endParen > startParen) {
                String prefix = mongo.substring(0, startParen + 1);
                String jsonPart = mongo.substring(startParen + 1, endParen);
                String suffix = mongo.substring(endParen);

                try {
                    Object parsed = JsonParser.parseString(jsonPart);
                    String prettyJson = GSON.toJson(parsed);
                    
                    if (!prettyJson.contains("\n") || jsonPart.length() < 50) {
                        return prefix + jsonPart + suffix;
                    }
                    
                    return prefix + "\n  " + prettyJson.replace("\n", "\n  ") + "\n" + suffix;
                } catch (Exception e) {
                    return mongo;
                }
            }

            return mongo;
        } catch (Exception e) {
            return mongo;
        }
    }
}