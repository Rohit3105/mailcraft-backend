package com.ai.email_writer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class EmailGeneratorService {

    private final RestClient restClient;
    private final EmailRepository emailRepository;

    // Create a bucket: 5 requests per minute
    private final Bucket bucket;

    @Value("${gemini.api.url}")
    private String apiUrl;

    @Value("${gemini.api.key}")
    private String apiKey;

    public EmailGeneratorService(RestClient.Builder restClientBuilder, EmailRepository emailRepository) {
        this.restClient = restClientBuilder.build();
        this.emailRepository = emailRepository;

        // Define the Rate Limit: 5 permits per 1 minute
        Bandwidth limit = Bandwidth.classic(50, Refill.intervally(50, Duration.ofMinutes(1)));
        this.bucket = Bucket.builder().addLimit(limit).build();
    }

    public String generateEmailReply(EmailRequest emailRequest) {
        // PRODUCTION GUARD: Check rate limit
        if (!bucket.tryConsume(1)) {
            throw new RuntimeException("Rate limit exceeded. Try again in a minute.");
        }

        String prompt = buildPrompt(emailRequest);
        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{ Map.of("text", prompt) })
                }
        );

        try {
            String response = restClient.post()
                    .uri(apiUrl + apiKey)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            String generatedText = extractResponseContent(response);

            EmailDraft draft = new EmailDraft();
            draft.setOriginalContent(emailRequest.getEmailContent());
            draft.setGeneratedReply(generatedText);
            draft.setTone(emailRequest.getTone());
            emailRepository.save(draft);

            return generatedText;
        } catch (Exception e) {
            return "Error: Could not reach AI service. " + e.getMessage();
        }
    }

    public List<EmailDraft> getAllHistory() {
        return emailRepository.findAll();
    }

    private String extractResponseContent(String response) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(response);
            return rootNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
        } catch (Exception e) { return "Parsing error."; }
    }

    private String buildPrompt(EmailRequest emailRequest) {
        return "Generate a " + emailRequest.getTone() + " email reply for: " + emailRequest.getEmailContent();
    }
}