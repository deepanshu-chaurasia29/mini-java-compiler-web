package com.deepu.minijava.web.controller;

import com.deepu.minijava.vm.MiniVM;
import com.deepu.minijava.web.dto.CompileRequest;
import com.deepu.minijava.web.dto.CompileResponse;
import com.deepu.minijava.web.service.CompilerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class CompilerController {

    private static final Set<String> EXAMPLES = Set.of(
            "hello", "arithmetic", "conditions", "loops", "scopes", "nested", "logic");
    // Room for a fully JSON-escaped 50,000-character program plus request metadata.
    static final int MAX_REQUEST_BYTES = 320 * 1024;

    private final CompilerService compilerService;
    private final ObjectMapper mapper;
    private final long stepLimit;
    private final Duration vmTimeout;
    private final CompileGate gate;

    public CompilerController(CompilerService compilerService, ObjectMapper mapper,
            @Value("${app.compile.max-steps:" + MiniVM.DEFAULT_MAX_STEPS + "}") long stepLimit,
            @Value("${app.compile.vm-timeout:0s}") Duration vmTimeout,
            @Value("${app.compile.max-concurrent:8}") int maxConcurrent,
            @Value("${app.compile.requests-per-minute:0}") int requestsPerMinute) {
        if (stepLimit < 1 || stepLimit > MiniVM.DEFAULT_MAX_STEPS || vmTimeout.isNegative()) {
            throw new IllegalArgumentException("Invalid VM step or time limit");
        }
        this.compilerService = compilerService;
        this.mapper = mapper;
        this.stepLimit = stepLimit;
        this.vmTimeout = vmTimeout;
        this.gate = new CompileGate(maxConcurrent, requestsPerMinute, System::nanoTime);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "MiniJava Compiler API", "version", "2.0.1",
                "maxSteps", stepLimit);
    }

    @GetMapping(value = "/examples/{name}", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> example(@PathVariable String name) throws IOException {
        if (!EXAMPLES.contains(name)) {
            return ResponseEntity.notFound().build();
        }
        String source = new ClassPathResource("examples/" + name + ".mj")
                .getContentAsString(StandardCharsets.UTF_8);
        return ResponseEntity.ok(source);
    }

    @PostMapping(value = "/compile", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CompileResponse> compile(HttpServletRequest http) throws IOException {
        if (!gate.tryAcquire()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, "1")
                    .body(CompileResponse.failure("The compiler is busy. Please retry in a moment.", 0));
        }
        try {
            // Bound the actual bytes before JSON parsing, including chunked requests with no Content-Length.
            if (http.getContentLengthLong() > MAX_REQUEST_BYTES) {
                return oversizedRequest();
            }
            byte[] body = http.getInputStream().readNBytes(MAX_REQUEST_BYTES + 1);
            if (body.length > MAX_REQUEST_BYTES) {
                return oversizedRequest();
            }
            return compileSource(mapper.readValue(body, CompileRequest.class));
        } catch (JacksonException exception) {
            return ResponseEntity.badRequest().body(CompileResponse.failure(
                    "Request must be valid JSON containing MiniJava source code.", 0));
        } finally {
            gate.release();
        }
    }

    private static ResponseEntity<CompileResponse> oversizedRequest() {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                .body(CompileResponse.failure("Request body exceeds 320 KiB.", 0));
    }

    private ResponseEntity<CompileResponse> compileSource(CompileRequest request) {
        if (request == null || request.sourceCode() == null || !request.sourceCode().isString()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(CompileResponse.failure("Request must contain a sourceCode string.", 0));
        }
        String sourceCode = request.sourceCode().asString();
        if (sourceCode.length() > CompilerService.MAX_SOURCE_LENGTH) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                    .body(CompileResponse.failure("Source code is too large. The maximum size is "
                            + CompilerService.MAX_SOURCE_LENGTH + " characters.", 0));
        }

        long maxSteps = stepLimit;
        var requestedSteps = request.maxSteps();
        if (requestedSteps != null && !requestedSteps.isNull()) {
            if (!requestedSteps.isIntegralNumber() || !requestedSteps.canConvertToLong()
                    || requestedSteps.longValue() < 1 || requestedSteps.longValue() > stepLimit) {
                return ResponseEntity.badRequest().body(CompileResponse.failure(
                        "maxSteps must be a whole number from 1 to " + stepLimit + ".", 0));
            }
            maxSteps = requestedSteps.longValue();
        }
        return ResponseEntity.ok(compilerService.compile(sourceCode, maxSteps, vmTimeout));
    }
}
