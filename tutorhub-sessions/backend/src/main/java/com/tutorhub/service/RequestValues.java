package com.tutorhub.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.tutorhub.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Strict reading of whole-number fields from a JSON body (no silent 1.5 -> 1 or "abc" -> 500). */
public final class RequestValues {
  private RequestValues() {}

  /** Returns null when the field is missing or JSON null; 400 when it is not a whole number. */
  public static Integer optionalInteger(JsonNode body, String field) {
    if (body == null || !body.isObject()) {
      if (body == null || body.isNull() || body.isMissingNode()) return null;
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request body must be a JSON object");
    }
    JsonNode value = body.get(field);
    if (value == null || value.isNull()) return null;
    if (value.isIntegralNumber() && value.canConvertToInt()) return value.intValue();
    if (value.isTextual() && value.asText().trim().matches("^-?\\d{1,9}$")) {
      return Integer.parseInt(value.asText().trim());
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, field + " must be a whole number");
  }
}
