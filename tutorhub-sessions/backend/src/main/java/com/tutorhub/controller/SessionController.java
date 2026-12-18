package com.tutorhub.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.model.SessionExtension;
import com.tutorhub.service.RequestValues;
import com.tutorhub.service.SessionService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
  private final SessionService sessionService;

  public SessionController(SessionService sessionService) {
    this.sessionService = sessionService;
  }

  @GetMapping
  public Map<String, List<TutoringSession>> listSessions(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String studentId) {
    return Map.of("sessions", sessionService.listSessions(status, studentId));
  }

  @PostMapping("/{id}/confirm")
  public Map<String, TutoringSession> confirmSession(@PathVariable Long id) {
    return Map.of("session", sessionService.confirmSession(id));
  }

  @PostMapping
  public ResponseEntity<Map<String, TutoringSession>> createSession(@RequestBody CreateSessionRequest request) {
    TutoringSession created = sessionService.createSession(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("session", created));
  }

  @PostMapping("/{id}/extensions")
  public Map<String, Object> extendSession(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    Integer extraHours = RequestValues.optionalInteger(body, "extraHours");
    return sessionService.extendSession(id, extraHours);
  }

  @GetMapping("/{id}/extensions")
  public Map<String, List<SessionExtension>> listExtensions(@PathVariable Long id) {
    return Map.of("history", sessionService.listExtensions(id));
  }

  @PostMapping("/{id}/complete")
  public Map<String, Object> completeSession(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    Integer pointsUsed = RequestValues.optionalInteger(body, "pointsUsed");
    Integer taughtHours = RequestValues.optionalInteger(body, "taughtHours");
    return sessionService.completeSession(id, pointsUsed, taughtHours);
  }
}
