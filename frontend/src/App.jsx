import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import Editor from '@monaco-editor/react';
import {
  Activity,
  Braces,
  Check,
  CircleAlert,
  CircleHelp,
  Code2,
  Copy,
  FileCode2,
  Play,
  RotateCcw,
  Terminal,
  ExternalLink,
  ChevronRight,
} from 'lucide-react';

const API_BASE = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '');

const INITIAL_SOURCE = `// Your first MiniJava program\nint age = 21;\nint marks = 85;\n\nprint(age);\nprint(marks);\nprint(10 + 20 * 3);`;

function App() {
  const [source, setSource] = useState(INITIAL_SOURCE);
  const [result, setResult] = useState(null);
  const [isRunning, setIsRunning] = useState(false);
  const [activeTab, setActiveTab] = useState('output');
  const [copied, setCopied] = useState(false);
  const editorRef = useRef(null);
  const runCodeRef = useRef(() => {});

  const sourceLines = useMemo(() => source.split('\n').length, [source]);

  const runCode = useCallback(async () => {
    if (!source.trim() || isRunning) return;

    setIsRunning(true);
    setResult(null);
    setActiveTab('output');

    try {
      const response = await fetch(`${API_BASE}/compile`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ sourceCode: source }),
      });

      const data = await response.json();
      if (!response.ok && !data.error) {
        throw new Error(data.message || `Request failed with status ${response.status}`);
      }

      setResult(data);
    } catch (error) {
      setResult({
        success: false,
        output: '',
        error: `Cannot connect to the compiler backend. Start the Spring Boot backend on port 8080.\n\nDetails: ${error.message}`,
        executionTimeMs: 0,
        instructionCount: 0,
        pipeline: [],
      });
    } finally {
      setIsRunning(false);
    }
  }, [source, isRunning]);

  useEffect(() => {
    runCodeRef.current = runCode;
  }, [runCode]);

  const handleEditorMount = useCallback((editor, monaco) => {
    editorRef.current = editor;
    editor.addCommand(
      monaco.KeyMod.CtrlCmd | monaco.KeyCode.Enter,
      () => runCodeRef.current(),
    );

    // Keep Monaco's measured character width and its mouse hit-testing in sync.
    // A late font swap is a common cause of the caret appearing one character away.
    const layoutEditor = () => {
      try {
        editor.remeasureFonts?.();
        editor.layout();
      } catch {
        // The editor can be disposing while fonts finish loading.
      }
    };

    requestAnimationFrame(layoutEditor);
    if (document.fonts?.ready) {
      document.fonts.ready.then(layoutEditor).catch(() => {});
    }
    editor.focus();
  }, []);

  const clearEditor = () => {
    setSource('');
    setResult(null);
    setActiveTab('output');
    editorRef.current?.focus();
  };

  const copyResult = async () => {
    const text = result?.output || result?.error || '';
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1400);
    } catch {
      setCopied(false);
    }
  };

  const pipeline = result?.pipeline || [];

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#top" aria-label="MiniJava home">
          <span className="brand-mark"><Braces size={21} strokeWidth={2.4} /></span>
          <span className="brand-copy">
            <strong>MiniJava</strong>
            <small>ONLINE COMPILER</small>
          </span>
        </a>

        <div className="topbar-center">
          <span className="version-pill">LANGUAGE V1.0</span>
          <span className="topbar-divider" />
          <span className="topbar-caption">A small Java-like language, running in your browser</span>
        </div>
      </header>

      <main id="top" className="workspace">
        <section className="intro-row">
          <h1>Write code. <span>Run it.</span></h1>
          <p>Try the MiniJava language without installing a compiler on your computer.</p>
          <a className="docs-link" href="https://github.com/deepanshu-chaurasia29/mini-java-compiler" target="_blank" rel="noreferrer">
            <CircleHelp size={16} /> Language guide <ExternalLink size={13} />
          </a>
        </section>

        <section className="compiler-layout">
          <section className="editor-panel">
            <div className="compiler-toolbar">
              <div className="file-label">
                <span className="file-icon"><FileCode2 size={16} /></span>
                <span>main.mj</span>
                <span className="file-dot" />
              </div>

              <div className="toolbar-actions">
                <button className="icon-button reset-button" type="button" onClick={clearEditor} title="Clear editor">
                  <RotateCcw size={15} /> <span>Clear</span>
                </button>
                <button className="run-button" type="button" onClick={runCode} disabled={isRunning || !source.trim()}>
                  {isRunning ? <span className="spinner" /> : <Play size={15} fill="currentColor" />}
                  <span>{isRunning ? 'Running...' : 'Run Code'}</span>
                  <kbd>Ctrl ↵</kbd>
                </button>
              </div>
            </div>

            <div className="editor-wrap">
              <Editor
                height="100%"
                width="100%"
                language="java"
                theme="vs-dark"
                value={source}
                onChange={(value) => setSource(value ?? '')}
                onMount={handleEditorMount}
                options={{
                  automaticLayout: true,
                  minimap: { enabled: false },
                  fontSize: 14,
                  lineHeight: 23,
                  fontFamily: "Consolas, 'Courier New', monospace",
                  fontLigatures: false,
                  padding: { top: 18, bottom: 18 },
                  scrollBeyondLastLine: false,
                  roundedSelection: true,
                  smoothScrolling: true,
                  cursorBlinking: 'smooth',
                  renderLineHighlight: 'all',
                  wordWrap: 'on',
                  tabSize: 2,
                  suggestOnTriggerCharacters: false,
                  quickSuggestions: false,
                  contextmenu: true,
                  scrollbar: { verticalScrollbarSize: 8, horizontalScrollbarSize: 8 },
                }}
              />
            </div>

            <div className="editor-statusbar">
              <div className="status-left">
                <span><Code2 size={13} /> MiniJava</span>
                <span>UTF-8</span>
                <span>Spaces: 2</span>
              </div>
              <div className="status-right">
                <span>{sourceLines} lines</span>
                <span>{source.length} characters</span>
              </div>
            </div>
          </section>

          <section className="output-panel">
            <div className="output-heading">
              <div className="output-tabs">
                <button className={activeTab === 'output' ? 'tab active' : 'tab'} onClick={() => setActiveTab('output')} type="button">
                  <Terminal size={15} /> Output
                </button>
                <button className={activeTab === 'details' ? 'tab active' : 'tab'} onClick={() => setActiveTab('details')} type="button">
                  <Activity size={15} /> Run details
                </button>
              </div>
              <div className="output-actions">
                {result && (
                  <span className={`run-state ${result.success ? 'success' : 'error'}`}>
                    {result.success ? <Check size={13} /> : <CircleAlert size={13} />}
                    {result.success ? 'Executed' : 'Failed'}
                  </span>
                )}
                <button className="copy-button" type="button" onClick={copyResult} disabled={!result || (!result.output && !result.error)}>
                  {copied ? <Check size={13} /> : <Copy size={13} />}
                  {copied ? 'Copied' : 'Copy'}
                </button>
              </div>
            </div>

            <div className={`output-body ${activeTab === 'details' ? 'details-body' : ''}`} aria-live="polite">
              {activeTab === 'output' ? (
                result ? (
                  result.success ? (
                    result.output
                      ? <pre className="console-output">{result.output}</pre>
                      : <div className="empty-output">Program finished successfully. <span>No output was printed.</span></div>
                  ) : (
                    <div className="error-output-stack">
                      {result.output && <><div className="console-label">Output produced before the runtime error</div><pre className="console-output">{result.output}</pre></>}
                      <pre className="console-error">{result.error}</pre>
                    </div>
                  )
                ) : (
                  <div className="placeholder-output">
                    <span className="terminal-placeholder-icon"><Terminal size={18} /></span>
                    <div><strong>Your program output will appear here</strong><span>Click Run Code or press Ctrl + Enter to execute.</span></div>
                  </div>
                )
              ) : (
                result ? (
                  <div className="pipeline-panel">
                    <div className="pipeline-intro">
                      <div>
                        <strong>Compiler pipeline</strong>
                        <span>See how your source code moves through each stage.</span>
                      </div>
                      <span className="pipeline-time">{result.executionTimeMs} ms</span>
                    </div>

                    {pipeline.length > 0 ? (
                      <div className="pipeline-list">
                        {pipeline.map((stage, index) => (
                          <article className={`pipeline-stage ${stage.status}`} key={`${stage.name}-${index}`}>
                            <div className="pipeline-stage-heading">
                              <span className="pipeline-number">{String(index + 1).padStart(2, '0')}</span>
                              <div className="pipeline-stage-title">
                                <strong>{stage.name}</strong>
                                <span>{stage.description}</span>
                              </div>
                              <span className={`stage-status ${stage.status}`}>
                                {stage.status === 'completed' ? 'Completed' : stage.status === 'failed' ? 'Failed' : 'Skipped'}
                              </span>
                              <ChevronRight className="stage-chevron" size={16} />
                            </div>
                            {stage.content && <pre className="stage-content">{stage.content}</pre>}
                          </article>
                        ))}
                      </div>
                    ) : (
                      <div className="pipeline-empty">No compiler-stage details are available for this request.</div>
                    )}
                    <div className="pipeline-summary">
                      <span>Generated instructions</span>
                      <strong>{result.instructionCount ?? 0}</strong>
                      <span>Compiler result</span>
                      <strong className={result.success ? 'detail-success' : 'detail-error'}>{result.success ? 'Successful' : 'Stopped'}</strong>
                    </div>
                    {result.error && <pre className="console-error pipeline-error">{result.error}</pre>}
                  </div>
                ) : (
                  <div className="placeholder-output">
                    <span className="terminal-placeholder-icon"><Activity size={18} /></span>
                    <div><strong>Compiler steps will appear here</strong><span>Run your MiniJava code to inspect Lexer, Parser, Semantic Analysis and Code Generation.</span></div>
                  </div>
                )
              )}
            </div>
          </section>
        </section>

        <section className="language-info">
          <div className="info-title"><Code2 size={17} /><strong>MiniJava V1 supports</strong></div>
          <div className="feature-list">
            <span><i /> Integer variables</span>
            <span><i /> Assignment</span>
            <span><i /> Arithmetic (+, -, *, /)</span>
            <span><i /> print()</span>
            <span><i /> // comments</span>
          </div>
          <p>MiniJava is an educational language subset. It is not the full Java programming language.</p>
        </section>

        <footer className="footer">
          <span>Built with Java 21 and Spring Boot</span>
          <span>MiniJava Compiler V1.0</span>
        </footer>
      </main>
    </div>
  );
}

export default App;
