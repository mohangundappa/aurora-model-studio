package com.aurora.studio.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GatewayServiceTest {
  private static final LlmRequest REQUEST =
      new LlmRequest(
          "task",
          "template",
          "1",
          Map.of("data", "value"),
          Map.of(
              "$id",
              "schema",
              "type",
              "object",
              "required",
              List.of("answer"),
              "properties",
              Map.of("answer", Map.of("type", "string"))),
          100,
          Duration.ofSeconds(1),
          RedactionPolicy.extractionDefault(),
          "instructions\n<data>value</data>");

  @Test
  void deterministicAdapterDispatchesToTheFirstResponderThatHandlesTheRequest() {
    LlmAdapterResponse refused =
        new LlmAdapterResponse(LlmOutcome.REFUSED, Map.of(), "a refusal", 0, 0, 0, false);
    DeterministicLlmAdapter adapter =
        new DeterministicLlmAdapter(
            List.of(
                request -> Optional.empty(),
                request -> request.equals(REQUEST) ? Optional.of(refused) : Optional.empty(),
                request -> {
                  throw new AssertionError("request was already handled");
                }));
    assertThat(adapter.complete(REQUEST)).isEqualTo(refused);
  }

  @Test
  void deterministicAdapterRefusesARequestWithNoResponder() {
    DeterministicLlmAdapter adapter =
        new DeterministicLlmAdapter(List.of(request -> Optional.empty()));
    assertThat(adapter.complete(REQUEST).outcome()).isEqualTo(LlmOutcome.REFUSED);
  }

  @Test
  void providerRefusalIsRecordedWithoutRetries() {
    LlmInvocationRepository invocations = mock(LlmInvocationRepository.class);
    when(invocations.record(any(), any(), any(), any())).thenReturn(UUID.randomUUID());
    LlmAdapter adapter =
        request ->
            new LlmAdapterResponse(LlmOutcome.REFUSED, Map.of(), "no evidence", 2, 0, 0, false);
    LlmResult result =
        new GatewayService(adapter, invocations, "deterministic", "deterministic")
            .complete(REQUEST);
    assertThat(result.outcome()).isEqualTo(LlmOutcome.REFUSED);
    assertThat(result.retryCount()).isZero();
  }

  @Test
  void malformedProviderResponseBecomesSchemaInvalidAfterTwoRetries() {
    LlmInvocationRepository invocations = mock(LlmInvocationRepository.class);
    when(invocations.record(any(), any(), any(), any())).thenReturn(UUID.randomUUID());
    LlmAdapter adapter =
        request -> new LlmAdapterResponse(LlmOutcome.OK, Map.of("answer", 42), null, 2, 1, 0, true);
    LlmResult result =
        new GatewayService(adapter, invocations, "deterministic", "deterministic")
            .complete(REQUEST);
    assertThat(result.outcome()).isEqualTo(LlmOutcome.SCHEMA_INVALID);
    assertThat(result.payload()).isEmpty();
    assertThat(result.retryCount()).isEqualTo(2);
  }
}
