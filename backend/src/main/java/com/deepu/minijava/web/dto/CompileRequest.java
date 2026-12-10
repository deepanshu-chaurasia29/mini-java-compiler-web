package com.deepu.minijava.web.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record CompileRequest(String sourceCode, JsonNode maxSteps) {
}
