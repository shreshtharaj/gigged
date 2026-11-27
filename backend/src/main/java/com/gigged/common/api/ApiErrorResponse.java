package com.gigged.common.api;

import java.util.Map;

public record ApiErrorResponse(int status, String code, String message, Map<String, String> fieldErrors) {
}