package com.pos.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Service to interact with the Google Gemini API.
 */
public class GeminiService {

    private static final String API_KEY = "AIzaSyDNjz_lxLtsMhLtUwPLwVn2BTbeAu4cV50";
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + API_KEY;
    private final HttpClient httpClient;

    public GeminiService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    /**
     * Sends a prompt to Gemini and returns the response text.
     * Retries once after a delay if rate-limited (429).
     */
    public String generateContent(String prompt) {
        String result = doRequest(prompt);
        // If rate-limited, wait and retry once
        if (result.startsWith("__RETRY__")) {
            try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
            result = doRequest(prompt);
            if (result.startsWith("__RETRY__")) {
                return "تم تجاوز الحد المجاني لاستخدام Gemini API اليوم.\n" +
                       "يرجى الانتظار بضع دقائق ثم المحاولة مرة أخرى، أو تفعيل خطة مدفوعة من Google Cloud.";
            }
        }
        return result;
    }

    private String doRequest(String prompt) {
        try {
            // Escape the prompt for JSON
            String escapedPrompt = prompt.replace("\\", "\\\\")
                                         .replace("\"", "\\\"")
                                         .replace("\n", "\\n")
                                         .replace("\r", "")
                                         .replace("\t", " ")
                                         .replace("\b", " ")
                                         .replace("\f", " ");

            String jsonPayload = "{" +
                    "\"contents\": [{" +
                    "  \"parts\": [{\"text\": \"" + escapedPrompt + "\"}]" +
                    "}]" +
                    "}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            System.out.println("Gemini API Status: " + response.statusCode());
            System.out.println("Gemini API URL: " + API_URL.substring(0, 80) + "...");

            if (response.statusCode() == 200) {
                return extractTextFromJson(response.body());
            } else if (response.statusCode() == 429) {
                System.err.println("Rate limited (429): " + response.body().substring(0, Math.min(200, response.body().length())));
                return "__RETRY__";
            } else {
                System.err.println("Gemini API Error: " + response.statusCode() + " - " + response.body());
                return "خطأ (كود " + response.statusCode() + "): " + response.body().substring(0, Math.min(300, response.body().length()));
            }

        } catch (java.net.ConnectException | java.net.UnknownHostException e) {
            return "لا يوجد اتصال بالإنترنت. يرجى التحقق من الشبكة والمحاولة مرة أخرى.";
        } catch (Exception e) {
            e.printStackTrace();
            return "عذراً، لا يمكن الوصول للذكاء الاصطناعي حالياً.";
        }
    }

    /**
     * Simple custom JSON parser to extract the "text" field from Gemini response.
     * Since we don't have a JSON library, we do it manually.
     */
    private String extractTextFromJson(String json) {
        String key = "\"text\": \"";
        int startIndex = json.indexOf(key);
        if (startIndex == -1) return "لم أتمكن من فهم الرد.";
        
        startIndex += key.length();
        
        // Find the matching unescaped double quote
        int endIndex = startIndex;
        boolean escaped = false;
        while (endIndex < json.length()) {
            char c = json.charAt(endIndex);
            if (escaped) {
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                break;
            }
            endIndex++;
        }
        
        String text = json.substring(startIndex, endIndex);
        
        // Unescape common JSON characters
        text = text.replace("\\n", "\n")
                   .replace("\\\"", "\"")
                   .replace("\\\\", "\\")
                   .replace("\\t", "\t");
                   
        return text;
    }
}
