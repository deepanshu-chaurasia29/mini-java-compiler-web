package com.deepu.minijava.web.controller;

import com.deepu.minijava.web.service.CompilerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CompilerControllerTest {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new CompilerController(new CompilerService())).build();

    @Test
    void reportsVersionAndServesBundledExamples() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value("2.0.0"));
        mvc.perform(get("/api/examples/nested"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("while (col <= row)")));
        mvc.perform(get("/api/examples/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void compilesV2AndReturnsReadableJumpInstructions() throws Exception {
        compile("""
                {"sourceCode":"boolean passed = 2 <= 3; if (passed) { print(passed); }"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.output").value("true" + System.lineSeparator()))
                .andExpect(jsonPath("$.pipeline[2].content").value(containsString("Declared boolean variables: passed")))
                .andExpect(jsonPath("$.pipeline[3].content").value(containsString("JUMP_IF_FALSE 8")));
    }

    @Test
    void returnsPartialOutputAtTheRequestedStepLimit() throws Exception {
        compile("""
                {"sourceCode":"print(true); while (true) {}", "maxSteps": 10}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.output").value("true" + System.lineSeparator()))
                .andExpect(jsonPath("$.error").value(containsString("Instruction limit of 10 exceeded")))
                .andExpect(jsonPath("$.pipeline[4].status").value("failed"));
    }

    @Test
    void stopsExcessiveOutputAndPreservesThePrintedLines() throws Exception {
        compile("""
                {"sourceCode":"while (true) { print(false); }"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.output").value(("false" + System.lineSeparator()).repeat(10000)))
                .andExpect(jsonPath("$.error").value(containsString("Output limit of 10000 lines exceeded")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.25", "100000001", "9223372036854775808", "\"10\"", "true"})
    void rejectsInvalidStepLimits(String limit) throws Exception {
        compile("{\"sourceCode\":\"print(1);\", \"maxSteps\":" + limit + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("maxSteps must be a whole number")));
    }

    @Test
    void rejectsMalformedRequestsAndOversizedSource() throws Exception {
        compile("{").andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        compile("{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        compile("{\"sourceCode\":\"" + "x".repeat(CompilerService.MAX_SOURCE_LENGTH + 1) + "\"}")
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.success").value(false));
    }

    private ResultActions compile(String body) throws Exception {
        return mvc.perform(post("/api/compile").contentType(APPLICATION_JSON).content(body));
    }
}
