package com.aurora.studio.gateway;

import java.util.Optional;

public interface DeterministicResponder {
  Optional<LlmAdapterResponse> respond(LlmRequest request);
}
