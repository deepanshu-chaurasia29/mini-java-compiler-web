package com.deepu.minijava.web.dto;

import java.util.List;

public record CompileResponse(
        boolean success,
        String output,
        String error,
        long executionTimeMs,
        int instructionCount,
        List<PipelineStage> pipeline
) {
    public CompileResponse {
        pipeline = pipeline == null ? List.of() : List.copyOf(pipeline);
    }

    public static CompileResponse success(
            String output,
            long executionTimeMs,
            int instructionCount,
            List<PipelineStage> pipeline
    ) {
        return new CompileResponse(true, output, null, executionTimeMs, instructionCount, pipeline);
    }

    public static CompileResponse failure(String error, long executionTimeMs) {
        return new CompileResponse(false, "", error, executionTimeMs, 0, List.of());
    }

    public static CompileResponse failure(
            String error,
            long executionTimeMs,
            List<PipelineStage> pipeline
    ) {
        return new CompileResponse(false, "", error, executionTimeMs, 0, pipeline);
    }

    public static CompileResponse failure(
            String partialOutput,
            String error,
            long executionTimeMs,
            int instructionCount,
            List<PipelineStage> pipeline
    ) {
        return new CompileResponse(false, partialOutput, error, executionTimeMs, instructionCount, pipeline);
    }
}
