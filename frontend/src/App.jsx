import { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from 'react';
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
} from 'lucide-react';

const CodeEditor = lazy(() => import('./CodeEditor.jsx'));
const API_BASE = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '');
const MAX_STEPS = 100_000_000;
const EXAMPLES = [
  ['conditions', 'Conditions'],
  ['loops', 'Loops'],
  ['scopes', 'Block scope'],
  ['nested', 'Nested loops'],
  ['logic', 'Short-circuit logic'],
  ['arithmetic', 'Arithmetic (v1)'],
  ['hello', 'Hello MiniJava (v1)'],
];

const INITIAL_SOURCE = `// Print the sum of the integers from 1 to 10.
int i = 1;
int sum = 0;

while (i <= 10) {
  sum = sum + i;
  i = i + 1;
}

boolean reachedGoal = sum >= 50;
print(sum);
print(reachedGoal);
`;

async function requireCompilerV2() {
  const response = await fetch(`${API_BASE}/health`, { cache: 'no-store' }).catch(() => null);
  const health = response?.ok ? await response.json().catch(() => null) : null;
  if (health?.status !== 'UP') {
    throw new Error('Cannot reach the compiler API. Start MiniJava v2 from this project’s backend folder.');
  }
  if (!/^2\./.test(health.version ?? '')) {
    const version = health.version ? `MiniJava v${health.version}` : 'an older MiniJava API';
    throw new Error(`The configured server is running ${version}. Start MiniJava v2 from this project’s backend folder.`);
  }
}

function App() {
  const [source, setSource] = useState(INITIAL_SOURCE);
  const [fileName, setFileName] = useState('main.mj');
  const [stepLimit, setStepLimit] = useState('');
  const [exampleError, setExampleError] = useState('');
  const [result, setResult] = useState(null);
  const [pending, setPending] = useState('');
  const [activeTab, setActiveTab] = useState('output');
  const [copied, setCopied] = useState(false);
  const editorRef = useRef(null);
  const runCodeRef = useRef(() => {});
  const requestInProgress = useRef(false);

  const sourceLines = useMemo(() => source.split('\n').length, [source]);
  const isRunning = pending === 'run';
  const maxSteps = stepLimit === '' ? undefined : Number(stepLimit);
  const invalidLimit = stepLimit !== ''
    && (!/^\d+$/.test(stepLimit) || maxSteps < 1 || maxSteps > MAX_STEPS);

  const runCode = useCallback(async () => {
    if (!source.trim() || requestInProgress.current || invalidLimit) return;

    requestInProgress.current = true;
    setPending('run');
    setResult(null);
    setActiveTab('output');
    setCopied(false);
    setExampleError('');

    try {
      await requireCompilerV2();
      const response = await fetch(`${API_BASE}/compile`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ sourceCode: source, maxSteps }),
      });

      const data = await response.json().catch(() => null);
      if (typeof data?.success !== 'boolean') {
        throw new Error(data?.message || `The compiler returned an unexpected response (HTTP ${response.status}).`);
      }

      setResult({ ...data, source });
    } catch (error) {
      setResult({
        success: false,
        output: '',
        error: error.message,
        executionTimeMs: 0,
        instructionCount: 0,
        pipeline: [],
      });
    } finally {
      requestInProgress.current = false;
      setPending('');
    }
  }, [source, invalidLimit, maxSteps]);

  useEffect(() => {
    runCodeRef.current = runCode;
  }, [runCode]);

  const handleEditorMount = useCallback((editor, monaco) => {
    editorRef.current = editor;
    editor.addAction({
      id: 'minijava.run',
      label: 'Run MiniJava program',
      keybindings: [monaco.KeyMod.CtrlCmd | monaco.KeyCode.Enter],
      run: () => runCodeRef.current(),
    });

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
  }, []);

  const loadExample = async (event) => {
    const name = event.target.value;
    if (!name || requestInProgress.current) return;
    requestInProgress.current = true;
    setPending('example');
    setExampleError('');
    try {
      await requireCompilerV2();
      const response = await fetch(`${API_BASE}/examples/${name}`);
      if (!response.ok || !response.headers.get('content-type')?.startsWith('text/plain')) {
        throw new Error(`Unexpected response (HTTP ${response.status}).`);
      }
      setSource(await response.text());
      setFileName(`${name}.mj`);
      setResult(null);
      setCopied(false);
      setActiveTab('output');
    } catch (error) {
      setExampleError(`Could not load ${name}.mj. ${error.message}`);
    } finally {
      requestInProgress.current = false;
      setPending('');
    }
  };

  const clearEditor = () => {
    setSource('');
    setFileName('main.mj');
    setResult(null);
    setCopied(false);
    setExampleError('');
    setActiveTab('output');
    editorRef.current?.focus();
  };

  const copyResult = async () => {
    const text = [result?.output, result?.error].filter(Boolean).join('\n');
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
  const sourceLocation = result?.source === source
    ? result.error?.match(/^\[(?:Lexical|Syntax|Semantic) Error\] line (\d+), column (\d+):/)
    : null;
  const goToError = () => {
    const position = { lineNumber: Number(sourceLocation[1]), column: Number(sourceLocation[2]) };
    editorRef.current?.setPosition(position);
    editorRef.current?.revealPositionInCenter(position);
    editorRef.current?.focus();
  };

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
          <span className="version-pill">LANGUAGE V2.0</span>
          <span className="topbar-divider" />
          <span className="topbar-caption">A small Java-like language, running in your browser</span>
        </div>
      </header>

      <main id="top" className="workspace">
        <section className="intro-row">
          <h1>MiniJava <span>Playground</span></h1>
          <p>Run a program and inspect its tokens, syntax tree, and VM instructions.</p>
          <a className="docs-link" href="#language-guide">
            <CircleHelp size={16} /> Language guide
          </a>
        </section>

        <section className="compiler-layout">
          <section className="editor-panel">
            <div className="compiler-toolbar">
              <div className="file-label">
                <span className="file-icon"><FileCode2 size={16} /></span>
                <span>{fileName}</span>
              </div>

              <div className="toolbar-actions">
                <button className="icon-button reset-button" type="button" onClick={clearEditor} title="Clear editor" disabled={Boolean(pending) || !source}>
                  <RotateCcw size={15} /> <span>Clear</span>
                </button>
                <button className="run-button" type="button" onClick={runCode} disabled={Boolean(pending) || !source.trim() || invalidLimit}>
                  {isRunning ? <span className="spinner" /> : <Play size={15} fill="currentColor" />}
                  <span>{isRunning ? 'Running...' : 'Run Code'}</span>
                  <kbd>Ctrl ↵</kbd>
                </button>
              </div>
            </div>

            <div className="editor-settings">
              <select aria-label="Load example" value="" onChange={loadExample} disabled={Boolean(pending)}>
                <option value="" disabled>{pending === 'example' ? 'Loading example…' : 'Load example'}</option>
                {EXAMPLES.map(([name, label]) => <option key={name} value={name}>{label}</option>)}
              </select>
              <label className="steps-setting">
                <span>Max VM steps</span>
                <input
                  value={stepLimit}
                  onChange={(event) => setStepLimit(event.target.value)}
                  placeholder="100,000,000"
                  inputMode="numeric"
                  aria-invalid={invalidLimit}
                  aria-describedby={invalidLimit ? 'steps-error' : undefined}
                  disabled={Boolean(pending)}
                />
              </label>
            </div>
            {invalidLimit && <p id="steps-error" className="settings-error" role="alert">Enter a whole number from 1 to 100,000,000.</p>}
            {exampleError && <p className="settings-error" role="alert">{exampleError}</p>}

            <div className="editor-wrap">
              <Suspense fallback={<p className="editor-loading">Loading editor…</p>}>
              <CodeEditor
                height="100%"
                width="100%"
                value={source}
                onChange={(value) => setSource(value ?? '')}
                onMount={handleEditorMount}
                options={{
                  automaticLayout: true,
                  readOnly: pending === 'example',
                  ariaLabel: 'MiniJava source code',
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
              </Suspense>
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
                <button className={activeTab === 'output' ? 'tab active' : 'tab'} aria-pressed={activeTab === 'output'} onClick={() => setActiveTab('output')} type="button">
                  <Terminal size={15} /> Output
                </button>
                <button className={activeTab === 'details' ? 'tab active' : 'tab'} aria-pressed={activeTab === 'details'} onClick={() => setActiveTab('details')} type="button">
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
              {result?.source != null && result.source !== source && <p className="result-note">Source changed since this run.</p>}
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
                      {sourceLocation && <button className="diagnostic-link" type="button" onClick={goToError}>Go to line {sourceLocation[1]}, column {sourceLocation[2]}</button>}
                    </div>
                  )
                ) : (
                  <div className="placeholder-output">
                    <span className="terminal-placeholder-icon"><Terminal size={18} /></span>
                    <div><strong>{isRunning ? 'Running your program…' : 'Your program output will appear here'}</strong>{!isRunning && <span>Run Code or press Ctrl / Cmd + Enter.</span>}</div>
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
                          <details className={`pipeline-stage ${stage.status}`} key={stage.name} open={stage.status === 'failed' || index === 3}>
                            <summary className="pipeline-stage-heading">
                              <div className="pipeline-stage-title">
                                <strong>{stage.name}</strong>
                                <span>{stage.description}</span>
                              </div>
                              <span className={`stage-status ${stage.status}`}>
                                {stage.status === 'completed' ? 'Completed' : stage.status === 'failed' ? 'Failed' : 'Skipped'}
                              </span>
                            </summary>
                            {stage.content && <pre className="stage-content">{stage.content}</pre>}
                          </details>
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

        <section className="language-info" id="language-guide">
          <h2 className="info-title"><Code2 size={17} /> MiniJava language guide</h2>
          <dl className="language-rules">
            <div><dt>Values and operators</dt><dd>Use <code>int</code> for arithmetic and comparisons, and <code>boolean</code> for logic. Equality compares two values of the same type. <code>&&</code> and <code>||</code> skip the right operand when the left decides the result.</dd></div>
            <div><dt>Conditions and loops</dt><dd>Use a boolean condition in parentheses and a body in braces with <code>if</code>, <code>else if</code>, and <code>while</code>.</dd></div>
            <div><dt>Blocks and output</dt><dd>Declare variables with an initial value. A name declared inside braces stays in that block. Use <code>print(value);</code> to display an integer or boolean.</dd></div>
          </dl>
        </section>

        <footer className="footer">
          <span>Built with Java 21 and Spring Boot</span>
          <span>MiniJava Compiler v2.0.1</span>
        </footer>
      </main>
    </div>
  );
}

export default App;
