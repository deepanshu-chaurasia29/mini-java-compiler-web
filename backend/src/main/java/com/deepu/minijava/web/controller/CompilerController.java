package com.deepu.minijava.web.controller;

import com.deepu.minijava.vm.MiniVM;
import com.deepu.minijava.web.dto.CompileRequest;
import com.deepu.minijava.web.dto.CompileResponse;
import com.deepu.minijava.web.service.CompilerService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class CompilerController {

    private static final Set<String> EXAMPLES = Set.of(
            "hello", "arithmetic", "conditions", "loops", "scopes", "nested", "logic");

    private final CompilerService compilerService;

    public CompilerController(CompilerService compilerService) {
        this.compilerService = compilerService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "MiniJava Compiler API", "version", "2.0.0");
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

    @PostMapping("/compile")
    public ResponseEntity<CompileResponse> compile(@RequestBody(required = false) CompileRequest request) {
        if (request == null || request.sourceCode() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(CompileResponse.failure("Request must contain a sourceCode field.", 0));
        }
        if (request.sourceCode().length() > CompilerService.MAX_SOURCE_LENGTH) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(CompileResponse.failure("Source code is too large. The maximum size is "
                            + CompilerService.MAX_SOURCE_LENGTH + " characters.", 0));
        }

        long maxSteps = MiniVM.DEFAULT_MAX_STEPS;
        var requestedSteps = request.maxSteps();
        if (requestedSteps != null && !requestedSteps.isNull()) {
            if (!requestedSteps.isIntegralNumber() || !requestedSteps.canConvertToLong()
                    || requestedSteps.longValue() < 1 || requestedSteps.longValue() > MiniVM.DEFAULT_MAX_STEPS) {
                return ResponseEntity.badRequest().body(CompileResponse.failure(
                        "maxSteps must be a whole number from 1 to " + MiniVM.DEFAULT_MAX_STEPS + ".", 0));
            }
            maxSteps = requestedSteps.longValue();
        }
        return ResponseEntity.ok(compilerService.compile(request.sourceCode(), maxSteps));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CompileResponse> invalidRequest() {
        return ResponseEntity.badRequest().body(CompileResponse.failure(
                "Request must be valid JSON containing MiniJava source code.", 0));
    }
}
