package com.aurora.studio.discovery;

import com.aurora.studio.gateway.DeterministicResponder;
import com.aurora.studio.gateway.LlmAdapterResponse;
import com.aurora.studio.gateway.LlmOutcome;
import com.aurora.studio.gateway.LlmRequest;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
class DiscoveryDeterministicResponder implements DeterministicResponder {
  @Override
  public Optional<LlmAdapterResponse> respond(LlmRequest request) {
    if (request.taskId().startsWith("discovery-explanation-")) {
      Object explanation = request.resolvedPromptInputs().get("deterministicExplanation");
      if (explanation instanceof String text && !text.isBlank()) {
        Map<String, Object> payload = Map.of("explanation", text);
        return Optional.of(
            new LlmAdapterResponse(
                LlmOutcome.OK,
                payload,
                null,
                request.renderedPrompt().length() / 4,
                payload.toString().length() / 4,
                payload.toString().length() * 0.0000025,
                false));
      }
      return Optional.of(
          new LlmAdapterResponse(
              LlmOutcome.REFUSED, Map.of(), "missing deterministic explanation", 0, 0, 0, false));
    }
    return Optional.empty();
  }
}
