package com.deepu.minijava.web.dto;

import tools.jackson.databind.JsonNode;

public record CompileRequest(JsonNode sourceCode, JsonNode maxSteps) {
}
