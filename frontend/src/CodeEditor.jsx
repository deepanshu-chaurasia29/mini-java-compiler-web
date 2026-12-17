import Editor, { loader } from '@monaco-editor/react';
import * as monaco from 'monaco-editor/esm/vs/editor/edcore.main.js';
import EditorWorker from 'monaco-editor/esm/vs/editor/editor.worker.js?worker';
import { themes } from './themes.js';

globalThis.MonacoEnvironment = { getWorker: () => new EditorWorker() };
loader.config({ monaco });

for (const theme of themes) {
  monaco.editor.defineTheme(`minijava-${theme.id}`, {
    base: theme.scheme === 'light' ? 'vs' : 'vs-dark',
    inherit: true,
    rules: [
      { token: 'comment', foreground: theme.muted.slice(1), fontStyle: 'italic' },
      { token: 'keyword', foreground: theme.keyword.slice(1) },
      { token: 'constant', foreground: theme.blue.slice(1) },
      { token: 'number', foreground: theme.number.slice(1) },
      { token: 'identifier', foreground: theme.text.slice(1) },
      { token: 'delimiter', foreground: theme.text.slice(1) },
    ],
    colors: {
      'editor.background': theme.canvas,
      'editor.foreground': theme.text,
      'editorCursor.foreground': theme.accent,
      'editorLineNumber.foreground': theme.muted,
      'editorLineNumber.activeForeground': theme.accent,
      'editor.lineHighlightBackground': theme.blue + '10',
      'editor.lineHighlightBorder': '#00000000',
      'editor.selectionBackground': theme.blue + '40',
      'editorIndentGuide.background1': theme.border,
    },
  });
}

monaco.languages.register({ id: 'minijava', extensions: ['.mj'] });
monaco.languages.setMonarchTokensProvider('minijava', {
  keywords: ['int', 'boolean', 'print', 'if', 'else', 'while'],
  tokenizer: {
    root: [
      [/\/\/.*$/, 'comment'],
      [/\b(?:true|false)\b/, 'constant'],
      [/[a-zA-Z_]\w*/, { cases: { '@keywords': 'keyword', '@default': 'identifier' } }],
      [/\d+/, 'number'],
      [/[(){}]/, '@brackets'],
      [/[;=+*/!<>&|-]/, 'delimiter'],
    ],
  },
});
monaco.languages.setLanguageConfiguration('minijava', {
  comments: { lineComment: '//' },
  brackets: [['{', '}'], ['(', ')']],
  autoClosingPairs: [
    { open: '{', close: '}', notIn: ['comment'] },
    { open: '(', close: ')', notIn: ['comment'] },
  ],
});

export default function CodeEditor(props) {
  return <Editor language="minijava" {...props} />;
}
