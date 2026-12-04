package com.aurora.studio.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfiguration {
  @Bean
  public LlmAdapter llmAdapter(
      ObjectMapper mapper,
      List<DeterministicResponder> responders,
      @Value("${studio.llm.provider:deterministic}") String provider,
      @Value("${OPENAI_API_KEY:}") String apiKey,
      @Value("${studio.llm.model:gpt-4o-mini}") String model,
      @Value("${studio.llm.endpoint:https://api.openai.com/v1/chat/completions}") String endpoint) {
    if ("openai".equalsIgnoreCase(provider)) {
      if (apiKey == null || apiKey.isBlank()) {
        throw new IllegalStateException(
            "OPENAI_API_KEY is required when studio.llm.provider=openai");
      }
      if (model == null || model.isBlank() || "deterministic".equalsIgnoreCase(model)) {
        throw new IllegalStateException(
            "studio.llm.model must name an OpenAI model when studio.llm.provider=openai"
                + " (received: "
                + model
                + ")");
      }
      return new OpenAiLlmAdapter(mapper, apiKey, model, URI.create(endpoint));
    }
    return new DeterministicLlmAdapter(responders);
  }
}
