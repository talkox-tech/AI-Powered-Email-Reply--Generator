package com.email.email_writer.service;

import com.email.email_writer.controller.EmailRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;


import java.util.Map;

import static org.springframework.http.RequestEntity.post;

@Service
public class EmailGeneratorService {

    @Value("${gemini.api.url}")
    private String GeminiURl;

    @Value("${gemini.api.key}")
    private String GeminiKey;



    private final WebClient webClient;
    public EmailGeneratorService(WebClient.Builder webClientBuilder) {

        this.webClient = webClientBuilder.build();
    }

    public Mono<String> generateEmailReply(EmailRequest emailRequest){
        String prompt = buildPrompt(emailRequest);


            Map<String,Object> requestBody  = Map.of("contents", new Object[]{
                    Map.of("parts", new Object[]{
                         Map.of("text", prompt)
                    })
            });
            return webClient.post()
                    .uri(GeminiURl)
                    .header("Content-Type","application/json")
                    .header("X-goog-api-key",GeminiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .map(this::extractResponseContent);

    }

    private String extractResponseContent(String response) {
        try{
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(response);
            return rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e) {
            return "Error processing request: " + e.getMessage();
        }

    }

    private String buildPrompt(EmailRequest emailRequest){
            StringBuilder prompt = new StringBuilder();
            prompt.append("Generate a professional email reply for the following email content:  " +
                    " please do not generate the subject line " +
                    "and not give the suggestions just give a reply based on given content");
            if(emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()){
                prompt.append(emailRequest.getTone()).append(" tone.");
            }

            prompt.append("\nOriginal email: ").append(emailRequest.getEmailContent());
            return prompt.toString();
    }
}
