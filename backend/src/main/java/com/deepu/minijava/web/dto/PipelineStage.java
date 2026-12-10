package com.deepu.minijava.web.dto;

/** One real compiler stage returned to the web UI for learning and debugging. */
public record PipelineStage(
        String name,
        String status,
        String description,
        String content
) {
}
