package com.tutorhub.service;

import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.exception.ApiException;
import com.tutorhub.model.SessionExtension;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.Student;
import com.tutorhub.model.Tutor;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.SessionExtensionRepository;
import com.tutorhub.repository.StudentRepository;
import com.tutorhub.repository.TutorRepository;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {
  public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
  public static final LocalTime CLOSING_TIME = LocalTime.of(21, 0);
  public static final int MAX_BOOKED_HOURS = 3;
  public static final int MAX_EXTENSION_COUNT = 2;
  public static final int MIN_EXTRA_HOURS = 1;
  public static final int MAX_EXTRA_HOURS = 2;
  /** Extra hours starting at or after this hour cost EVENING_RATE_PERCENT of the hourly rate. */
  public static final int EVENING_START_HOUR = 18;
  public static final int EVENING_RATE_PERCENT = 150;
  /** Points can pay at most this percent of the session total. */
  public static final int MAX_POINTS_PERCENT = 30;
  public static final int VND_PER_POINT = 1000;
  /** One point is earned for every full 10,000 VND paid. */
  public static final int VND_PER_EARNED_POINT = 10000;

  private final TutoringSessionRepository sessionRepository;
  private final TutorRepository tutorRepository;
  private final StudentRepository studentRepository;
  private final SessionExtensionRepository extensionRepository;
  private final String configuredToday;

  public SessionService(
      TutoringSessionRepository sessionRepository,
      TutorRepository tutorRepository,
      StudentRepository studentRepository,
      SessionExtensionRepository extensionRepository,
      @Value("${tutorhub.today:2026-12-23}") String configuredToday) {
    this.sessionRepository = sessionRepository;
    this.tutorRepository = tutorRepository;
    this.studentRepository = studentRepository;
    this.extensionRepository = extensionRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Tutor> listTutors() {
    return tutorRepository.findAllByOrderByIdAsc();
  }

  public List<Student> listStudents() {
    return studentRepository.findAllByOrderByIdAsc();
  }

  public List<TutoringSession> listSessions(String statusFilter, String studentIdFilter) {
    SessionStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = SessionStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }
    Long studentId = null;
    if (studentIdFilter != null && !studentIdFilter.isEmpty()) {
      if (!studentIdFilter.matches("^[1-9]\\d{0,17}$")) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "studentId must be a positive integer");
      }
      studentId = Long.parseLong(studentIdFilter);
      if (!studentRepository.existsById(studentId)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Student not found");
      }
    }

    // Sorted in the database: date DESC, start time ASC, id ASC. Filtering below keeps that order.
    List<TutoringSession> sessions = sessionRepository.findAllByOrderBySessionDateDescStartTimeAscIdAsc();
    if (status != null) {
      final SessionStatus targetStatus = status;
      sessions = sessions.stream().filter(s -> s.getStatus() == targetStatus).toList();
    }
    if (studentId != null) {
      final Long targetStudentId = studentId;
      sessions = sessions.stream().filter(s -> s.getStudent().getId().equals(targetStudentId)).toList();
    }
    return sessions;
  }

  public TutoringSession findSession(Long sessionId) {
    return sessionRepository.findById(sessionId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Session not found"));
  }

  /** PENDING -> CONFIRMED, only when the session date is today or later. */
  @Transactional
  public TutoringSession confirmSession(Long sessionId) {
    TutoringSession session = findSession(sessionId);
    if (session.getStatus() != SessionStatus.PENDING) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING sessions can be confirmed");
    }
    if (session.getSessionDate().isBefore(getToday())) {
      throw new ApiException(HttpStatus.CONFLICT, "The session date has already passed");
    }
    session.setStatus(SessionStatus.CONFIRMED);
    return sessionRepository.save(session);
  }

  /** Hours of the student's sessions (not CANCELLED) in the Monday-Sunday week of the given date. */
  private int bookedHoursInWeek(Long studentId, LocalDate date, Long ignoredSessionId) {
    LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate weekEnd = weekStart.plusDays(6);
    return sessionRepository
        .findByStudentIdAndSessionDateBetweenAndStatusNot(studentId, weekStart, weekEnd, SessionStatus.CANCELLED)
        .stream()
        .filter(s -> !s.getId().equals(ignoredSessionId))
        .mapToInt(TutoringSession::getHours)
        .sum();
  }

  public TutoringSession createSession(CreateSessionRequest request) {
    if (request == null || request.getTutorId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "tutorId is required");
    }
    if (request.getStudentId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "studentId is required");
    }
    Tutor tutor = tutorRepository.findById(request.getTutorId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tutor not found"));
    Student student = studentRepository.findById(request.getStudentId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    LocalDate sessionDate = parseStrictDate(request.getSessionDate(), "sessionDate");
    if (sessionDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "sessionDate cannot be in the past");
    }
    String rawStart = request.getStartTime();
    if (rawStart == null || !rawStart.matches("^\\d{2}:00$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime must be a whole hour HH:00");
    }
    LocalTime startTime;
    try {
      startTime = LocalTime.parse(rawStart);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime is not a valid time");
    }
    Integer hours = request.getHours();
    if (hours == null || hours < 1 || hours > MAX_BOOKED_HOURS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "hours must be 1, 2 or 3");
    }
    if (startTime.isBefore(OPENING_TIME) || startTime.getHour() + hours > CLOSING_TIME.getHour()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A session must be between 08:00 and 21:00");
    }
    if (!sessionRepository.findByTutorIdAndSessionDateAndStatusNot(
        tutor.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Tutor already has a session on this date");
    }
    if (!sessionRepository.findByStudentIdAndSessionDateAndStatusNot(
        student.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student already has a session on this date");
    }
    if (bookedHoursInWeek(student.getId(), sessionDate, -1L) + hours > student.getWeeklyHourLimit()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student weekly hour limit exceeded");
    }

    TutoringSession session = new TutoringSession();
    session.setTutor(tutor);
    session.setStudent(student);
    session.setSessionDate(sessionDate);
    session.setStartTime(startTime);
    session.setHours(hours);
    session.setPrice(hours * tutor.getHourlyRate());
    session.setStatus(SessionStatus.PENDING);
    return sessionRepository.save(session);
  }

  /** Fee of one extra hour that starts at startHour (0-23): 100% before 18:00, 150% from 18:00. */
  public static int extraHourFee(int hourlyRate, int startHour) {
    if (startHour < EVENING_START_HOUR) {
      return hourlyRate;
    }
    return hourlyRate * EVENING_RATE_PERCENT / 100;
  }

  /** Every extra hour is priced on its own start time; the first one starts at the current end hour. */
  public static int calculateExtensionFee(int hourlyRate, int currentEndHour, int extraHours) {
    int fee = 0;
    for (int i = 0; i < extraHours; i++) {
      fee += extraHourFee(hourlyRate, currentEndHour + i);
    }
    return fee;
  }

  public List<SessionExtension> listExtensions(Long sessionId) {
    findSession(sessionId);
    return extensionRepository.findBySessionIdOrderByIdAsc(sessionId);
  }

  @Transactional
  public Map<String, Object> extendSession(Long sessionId, Integer extraHours) {
    if (extraHours == null || extraHours < MIN_EXTRA_HOURS || extraHours > MAX_EXTRA_HOURS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraHours must be 1 or 2");
    }
    TutoringSession session = findSession(sessionId);
    if (session.getStatus() != SessionStatus.PENDING && session.getStatus() != SessionStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only PENDING or CONFIRMED sessions can get extra hours");
    }
    LocalDate today = getToday();
    if (session.getSessionDate().isBefore(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "The session date has already passed");
    }
    if (session.getExtensionCount() >= MAX_EXTENSION_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "A session can get extra hours at most 2 times");
    }
    int oldEndHour = session.getStartTime().getHour() + session.getHours();
    int newEndHour = oldEndHour + extraHours;
    if (newEndHour > CLOSING_TIME.getHour()) {
      throw new ApiException(HttpStatus.CONFLICT, "The session must end by 21:00");
    }
    Student student = session.getStudent();
    int otherHoursInWeek = bookedHoursInWeek(student.getId(), session.getSessionDate(), session.getId());
    if (otherHoursInWeek + session.getHours() + extraHours > student.getWeeklyHourLimit()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student weekly hour limit exceeded");
    }

    int fee = calculateExtensionFee(session.getTutor().getHourlyRate(), oldEndHour, extraHours);
    session.setHours(session.getHours() + extraHours);
    session.setExtensionCount(session.getExtensionCount() + 1);
    session.setExtensionFee(session.getExtensionFee() + fee);
    TutoringSession saved = sessionRepository.save(session);

    SessionExtension extension = new SessionExtension();
    extension.setSessionId(saved.getId());
    extension.setOldEndTime(LocalTime.of(oldEndHour, 0));
    extension.setNewEndTime(LocalTime.of(newEndHour, 0));
    extension.setExtraHours(extraHours);
    extension.setFee(fee);
    extension.setCreatedDate(today);
    extensionRepository.save(extension);

    List<SessionExtension> history = extensionRepository.findBySessionIdOrderByIdAsc(saved.getId());
    return Map.of("session", saved, "fee", fee, "history", history);
  }

  /**
   * CONFIRMED -> COMPLETED. pointsUsed defaults to 0. taughtHours (null = full booking) is the
   * self-decided rule for a session shortened by the tutor: the student pays only the taught share.
   */
  @Transactional
  public Map<String, Object> completeSession(Long sessionId, Integer pointsUsedInput, Integer taughtHoursInput) {
    int pointsUsed = pointsUsedInput == null ? 0 : pointsUsedInput;
    if (pointsUsed < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "pointsUsed must be a whole number >= 0");
    }
    TutoringSession session = findSession(sessionId);
    int bookedHours = session.getHours();
    int taughtHours = taughtHoursInput == null ? bookedHours : taughtHoursInput;
    if (taughtHours < 1 || taughtHours > bookedHours) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "taughtHours must be between 1 and " + bookedHours);
    }
    if (session.getStatus() != SessionStatus.CONFIRMED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only CONFIRMED sessions can be completed");
    }
    LocalDate today = getToday();
    if (session.getSessionDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "The session date has not come yet");
    }

    int total = chargeableTotal(session.getPrice() + session.getExtensionFee(), taughtHours, bookedHours);
    int maxPoints = maxUsablePoints(total);
    if (pointsUsed > maxPoints) {
      throw new ApiException(HttpStatus.CONFLICT, "Points can pay at most 30% of the total (max " + maxPoints + " points)");
    }
    Student student = session.getStudent();
    if (pointsUsed > student.getPoints()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student only has " + student.getPoints() + " points");
    }
    int paidAmount = total - pointsUsed * VND_PER_POINT;
    int pointsEarned = paidAmount / VND_PER_EARNED_POINT;

    session.setPointsUsed(pointsUsed);
    session.setPaidAmount(paidAmount);
    session.setPointsEarned(pointsEarned);
    session.setTaughtHours(taughtHours < bookedHours ? taughtHours : null);
    session.setStatus(SessionStatus.COMPLETED);
    session.setCompletedDate(today);
    student.setPoints(student.getPoints() - pointsUsed + pointsEarned);
    studentRepository.save(student);
    TutoringSession saved = sessionRepository.save(session);
    return Map.of("session", saved, "studentPoints", student.getPoints());
  }

  /** Full total when taughtHours == bookedHours; otherwise the taught share, rounded down to whole VND. */
  public static int chargeableTotal(int fullTotal, int taughtHours, int bookedHours) {
    return (int) ((long) fullTotal * taughtHours / bookedHours);
  }

  /** floor(total x 30% / 1000), computed with integers only. */
  public static int maxUsablePoints(int total) {
    return (int) ((long) total * MAX_POINTS_PERCENT / 100 / VND_PER_POINT);
  }
}
