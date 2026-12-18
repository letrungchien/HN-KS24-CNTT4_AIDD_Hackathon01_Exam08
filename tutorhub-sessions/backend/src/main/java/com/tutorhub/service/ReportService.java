package com.tutorhub.service;

import com.tutorhub.exception.ApiException;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ReportService {
  private final TutoringSessionRepository sessionRepository;
  private final SessionService sessionService;

  public ReportService(TutoringSessionRepository sessionRepository, SessionService sessionService) {
    this.sessionRepository = sessionRepository;
    this.sessionService = sessionService;
  }

  /** Completed / cancelled counts, cancellation rate (%) and revenue of sessions dated from..to (inclusive). */
  public Map<String, Object> sessionReport(String rawFrom, String rawTo) {
    LocalDate from = sessionService.parseStrictDate(rawFrom, "from");
    LocalDate to = sessionService.parseStrictDate(rawTo, "to");
    if (from.isAfter(to)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "from must not be after to");
    }
    List<TutoringSession> sessions = sessionRepository.findBySessionDateBetween(from, to);
    int completedCount = 0;
    int cancelledCount = 0;
    long revenue = 0;
    for (TutoringSession session : sessions) {
      if (session.getStatus() == SessionStatus.COMPLETED) {
        completedCount++;
        revenue += session.getPaidAmount();
      } else if (session.getStatus() == SessionStatus.CANCELLED) {
        cancelledCount++;
      }
    }

    Map<String, Object> report = new LinkedHashMap<>();
    report.put("from", from.toString());
    report.put("to", to.toString());
    report.put("completedCount", completedCount);
    report.put("cancelledCount", cancelledCount);
    report.put("cancellationRate", cancellationRate(cancelledCount, completedCount + cancelledCount));
    report.put("revenue", revenue);
    return report;
  }

  /** round_half_up(cancelled * 100 / counted) with integers; 0 when nothing is counted. */
  public static int cancellationRate(int cancelled, int counted) {
    if (counted == 0) {
      return 0;
    }
    return (cancelled * 200 + counted) / (2 * counted);
  }
}
