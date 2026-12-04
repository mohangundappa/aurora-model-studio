package com.aurora.studio.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.aurora.studio.gateway.DeterministicResponder;
import com.aurora.studio.gateway.GatewayConfiguration;
import com.aurora.studio.gateway.LlmAdapter;
import com.aurora.studio.gateway.LlmOutcome;
import com.aurora.studio.gateway.LlmRequest;
import com.aurora.studio.gateway.RedactionPolicy;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig({GatewayConfiguration.class, DeterministicLlmDispatchTest.Responders.class})
class DeterministicLlmDispatchTest {
  @Autowired LlmAdapter adapter;

  @TestConfiguration
  @ComponentScan(
      basePackages = "com.aurora.studio",
      useDefaultFilters = false,
      includeFilters =
          @ComponentScan.Filter(
              type = FilterType.ASSIGNABLE_TYPE,
              classes = DeterministicResponder.class))
  static class Responders {
    @Bean
    ObjectMapper objectMapper() {
      return new ObjectMapper();
    }
  }

  @Test
  void dispatchesTargetingAndFeatureDesign() {
    var targeting = adapter.complete(request("targeting-design-example", Map.of()));
    var feature = adapter.complete(request("feature-design-example", Map.of()));
    assertThat(targeting.outcome()).isEqualTo(LlmOutcome.OK);
    assertThat((List<?>) targeting.payload().get("drafts")).hasSize(2);
    assertThat(feature.outcome()).isEqualTo(LlmOutcome.OK);
    assertThat((List<?>) feature.payload().get("drafts")).hasSize(1);
    assertThat(feature.payload().toString()).contains("recent-session-engagement");
  }

  @Test
  void dispatchesDiscoveryExplanationsIncludingRefusals() {
    var explanation =
        adapter.complete(
            request("discovery-explanation-example", Map.of("deterministicExplanation", "proof")));
    assertThat(explanation.payload()).containsExactlyEntriesOf(Map.of("explanation", "proof"));
    assertThat(explanation.cost()).isEqualTo(explanation.payload().toString().length() * 0.0000025);
    var refused = adapter.complete(request("discovery-explanation-example", Map.of()));
    assertThat(refused.outcome()).isEqualTo(LlmOutcome.REFUSED);
    assertThat(refused.message()).isEqualTo("missing deterministic explanation");
  }

  @Test
  void extractionFallbackIsByteIdenticalAcrossRuns() throws Exception {
    LlmRequest grounded =
        request(
            "interpret-example",
            Map.of(
                "structuralFacts", Map.of("name", "guest-value"),
                "evidenceExcerpts", List.of("guest-value is a hotel feature"),
                "interpretationFields", Map.of("businessRationale", "guest-value")));
    var response = adapter.complete(grounded);
    assertThat(response.outcome()).isEqualTo(LlmOutcome.OK);
    assertThat(response).isEqualTo(adapter.complete(grounded));
    ObjectMapper mapper = new ObjectMapper();
    assertThat(mapper.writeValueAsBytes(response))
        .containsExactly(mapper.writeValueAsBytes(adapter.complete(grounded)));
    assertThat(response.payload()).containsKeys("fields", "relationships");
  }

  private LlmRequest request(String taskId, Map<String, Object> inputs) {
    return new LlmRequest(
        taskId,
        "template",
        "1",
        inputs,
        Map.of(),
        100,
        Duration.ofSeconds(1),
        RedactionPolicy.extractionDefault(),
        "instructions");
  }
}
