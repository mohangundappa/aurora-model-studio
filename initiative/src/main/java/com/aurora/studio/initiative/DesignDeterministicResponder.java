package com.aurora.studio.initiative;

import com.aurora.studio.gateway.DeterministicResponder;
import com.aurora.studio.gateway.LlmAdapterResponse;
import com.aurora.studio.gateway.LlmOutcome;
import com.aurora.studio.gateway.LlmRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
class DesignDeterministicResponder implements DeterministicResponder {
  @Override
  public Optional<LlmAdapterResponse> respond(LlmRequest request) {
    if (request.taskId().startsWith("targeting-design-")) {
      Map<String, Object> rejected =
          Map.of(
              "cohortSql",
              "SELECT event_id, event_time FROM raw_events WHERE event_name = 'BOOKING_COMPLETED' AND event_time <= :as_of",
              "labelSql",
              "SELECT event_id, CASE WHEN event_name = 'BOOKING_COMPLETED' THEN 1 ELSE 0 END AS label FROM raw_events WHERE event_time > :as_of AND event_time <= :as_of + interval '30 days'",
              "asOfSemantics",
              "Cohort features are available at the event_time as-of point.");
      Map<String, Object> accepted =
          Map.of(
              "cohortSql",
              "SELECT event_id, event_time FROM raw_events WHERE event_time <= :as_of AND event_time > :as_of - interval '30 days'",
              "labelSql",
              "SELECT event_id, CASE WHEN event_name = 'BOOKING_COMPLETED' THEN 1 ELSE 0 END AS label FROM raw_events WHERE event_time > :as_of AND event_time <= :as_of + interval '30 days'",
              "asOfSemantics",
              "Cohort features are available at the event_time as-of point.");
      Map<String, Object> payload = Map.of("drafts", List.of(rejected, accepted));
      return Optional.of(
          new LlmAdapterResponse(
              LlmOutcome.OK,
              payload,
              null,
              request.renderedPrompt().length() / 4,
              payload.toString().length() / 4,
              payload.toString().length() * 0.00001,
              false));
    }
    if (request.taskId().startsWith("feature-design-")) {
      Map<String, Object> feature =
          Map.of(
              "name",
              "recent-session-engagement",
              "businessDefinition",
              "Count of recent customer session events before scoring.",
              "entity",
              "session",
              "observationWindow",
              "30d ending strictly before as-of",
              "pointInTimeAvailable",
              true,
              "sourceColumns",
              List.of("session_id", "event_time", "event_name"),
              "asOfSemantics",
              "Available strictly before as-of.");
      Map<String, Object> payload = Map.of("drafts", List.of(feature));
      return Optional.of(
          new LlmAdapterResponse(
              LlmOutcome.OK,
              payload,
              null,
              request.renderedPrompt().length() / 4,
              payload.toString().length() / 4,
              payload.toString().length() * 0.00001,
              false));
    }
    return Optional.empty();
  }
}
