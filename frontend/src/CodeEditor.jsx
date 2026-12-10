import Editor, { loader } from '@monaco-editor/react';
import * as monaco from 'monaco-editor/esm/vs/editor/edcore.main.js';
import EditorWorker from 'monaco-editor/esm/vs/editor/editor.worker.js?worker';

globalThis.MonacoEnvironment = { getWorker: () => new EditorWorker() };
loader.config({ monaco });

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
  return <Editor language="minijava" theme="vs-dark" height="100%" {...props} />;
}
