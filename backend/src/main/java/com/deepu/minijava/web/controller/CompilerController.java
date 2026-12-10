package com.deepu.minijava.web.controller;

import com.deepu.minijava.web.dto.CompileRequest;
import com.deepu.minijava.web.dto.CompileResponse;
import com.deepu.minijava.web.service.CompilerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class CompilerController {

    private final CompilerService compilerService;

    public CompilerController(CompilerService compilerService) {
        this.compilerService = compilerService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "MiniJava Compiler API");
    }

    @PostMapping("/compile")
    public ResponseEntity<CompileResponse> compile(@RequestBody(required = false) CompileRequest request) {
        if (request == null || request.sourceCode() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(CompileResponse.failure("Request must contain a sourceCode field.", 0));
        }
        if (request.sourceCode().length() > 50_000) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(CompileResponse.failure("Source code is too large. The maximum size is 50000 characters.", 0));
        }
        return ResponseEntity.ok(compilerService.compile(request.sourceCode()));
    }
}
