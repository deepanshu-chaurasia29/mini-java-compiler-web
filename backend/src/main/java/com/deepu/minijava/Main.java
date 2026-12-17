package com.deepu.minijava;

import com.deepu.minijava.codegen.CodeGenerator;
import com.deepu.minijava.codegen.Instruction;
import com.deepu.minijava.diagnostics.CompileException;
import com.deepu.minijava.diagnostics.VmException;
import com.deepu.minijava.lexer.Lexer;
import com.deepu.minijava.lexer.Token;
import com.deepu.minijava.parser.Parser;
import com.deepu.minijava.parser.ast.AstPrinter;
import com.deepu.minijava.parser.ast.Program;
import com.deepu.minijava.semantic.SemanticAnalyzer;
import com.deepu.minijava.vm.MiniVM;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/** Entry point: Source File -> Lexer -> Parser -> SemanticAnalyzer -> CodeGenerator -> MiniVM -> Output */
public class Main {

  private static final int EXIT_OK = 0;
  private static final int EXIT_ERROR = 1;   // compile error or runtime error in the .mj program
  private static final int EXIT_USAGE = 2;   // wrong command line or unreadable file

  public static void main(String[] args) {
    System.exit(run(args, System.out, System.err));
  }

  /** Does all the work and returns the exit code. Kept separate from main() so tests can call it. */
  static int run(String[] args, PrintStream out, PrintStream err) {
    boolean showTokens = false;
    boolean showAst = false;
    boolean showCode = false;
    long maxSteps = MiniVM.DEFAULT_MAX_STEPS;
    String fileName = null;

    for (int index = 0; index < args.length; index++) {
      String arg = args[index];
      if (arg.equals("--tokens")) {
        showTokens = true;
      } else if (arg.equals("--ast")) {
        showAst = true;
      } else if (arg.equals("--show-code")) {
        showCode = true;
      } else if (arg.equals("--max-steps")) {
        try {
          maxSteps = index + 1 < args.length ? Long.parseLong(args[++index]) : 0;
        } catch (NumberFormatException e) {
          maxSteps = 0;
        }
        if (maxSteps <= 0) {
          err.println("--max-steps requires a positive whole number.");
          return usage(err);
        }
      } else if (arg.startsWith("--")) {
        err.println("Unknown option: " + arg);
        return usage(err);
      } else if (fileName == null) {
        fileName = arg;
      } else {
        err.println("Only one source file is allowed.");
        return usage(err);
      }
    }

    if (fileName == null) {
      return usage(err);
    }
    if (!fileName.endsWith(".mj")) {
      err.println("The source file must have the .mj extension: " + fileName);
      return EXIT_USAGE;
    }

    String source;
    try {
      source = readSource(Path.of(fileName));
    } catch (IOException | InvalidPathException e) {
      err.println("Cannot read file '" + fileName + "': " + e.getMessage());
      return EXIT_USAGE;
    }

    try {
      List<Token> tokens = new Lexer(source).scanTokens();

      if (showTokens) {                       // this option stays for the whole project
        for (Token token : tokens) {
          out.println(token);
        }
        return EXIT_OK;
      }

      Program program = new Parser(tokens).parse();

      if (showAst) {                          // this option stays for the whole project
        out.println(AstPrinter.print(program));
        return EXIT_OK;
      }

      new SemanticAnalyzer().analyze(program);
      List<Instruction> code = new CodeGenerator().generate(program);

      if (showCode) {                         // this option stays for the whole project
        for (int i = 0; i < code.size(); i++) {
          out.printf("%3d  %s%n", i, code.get(i));
        }
      }

      new MiniVM(code, out, maxSteps).run();
      return EXIT_OK;
    } catch (CompileException e) {
      err.println(e.format());
      return EXIT_ERROR;
    } catch (VmException e) {
      err.println(e.format());
      return EXIT_ERROR;
    } catch (StackOverflowError e) {
      err.println("Compilation stopped because the program is nested too deeply.");
      return EXIT_ERROR;
    }
  }

  private static String readSource(Path path) throws IOException {
    String text = Files.readString(path, StandardCharsets.UTF_8);
    if (text.startsWith("\uFEFF")) {            // remove the invisible BOM some Windows editors add
      text = text.substring(1);
    }
    return text;
  }

  private static int usage(PrintStream err) {
    err.println("Usage: java -jar minijava-compiler.jar [--tokens] [--ast] [--show-code] [--max-steps N] <file.mj>");
    return EXIT_USAGE;
  }
}
