package com.aurora.studio.gateway;

import java.util.List;
import java.util.Map;

public class DeterministicLlmAdapter implements LlmAdapter {
  private final List<DeterministicResponder> responders;

  public DeterministicLlmAdapter(List<DeterministicResponder> responders) {
    this.responders = List.copyOf(responders);
  }

  @Override
  public LlmAdapterResponse complete(LlmRequest request) {
    for (DeterministicResponder responder : responders) {
      var response = responder.respond(request);
      if (response.isPresent()) return response.get();
    }
    return new LlmAdapterResponse(
        LlmOutcome.REFUSED, Map.of(), "no deterministic responder", 0, 0, 0, false);
  }
}
