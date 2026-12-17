import { useEffect, useRef, useState } from 'react';
import { BookOpen, Braces, Check, ChevronDown, Palette, X } from 'lucide-react';
import { themes } from './themes.js';

function ThemePicker({ theme, onChange }) {
  const [open, setOpen] = useState(false);
  const picker = useRef(null);
  const trigger = useRef(null);

  useEffect(() => {
    if (!open) return;
    const closeOutside = (event) => {
      if (!picker.current.contains(event.target)) setOpen(false);
    };
    document.addEventListener('pointerdown', closeOutside);
    document.addEventListener('focusin', closeOutside);
    return () => {
      document.removeEventListener('pointerdown', closeOutside);
      document.removeEventListener('focusin', closeOutside);
    };
  }, [open]);

  function close() {
    setOpen(false);
    trigger.current.focus();
  }

  return (
    <div className="theme-picker" ref={picker}
      onKeyDown={event => { if (open && event.key === 'Escape') close(); }}
    >
      <button type="button" className="header-button theme-trigger" ref={trigger}
        aria-expanded={open} aria-controls="theme-options" aria-label={`Theme, current theme ${theme.name}`}
        onClick={() => setOpen(!open)}
      >
        <Palette size={17} /><span>Theme</span><ChevronDown size={14} />
      </button>
      <div id="theme-options" className="theme-options" role="group" aria-label="Choose theme" hidden={!open}>
        {themes.map(option => (
          <button key={option.id} type="button" aria-pressed={theme.id === option.id}
            onClick={() => { onChange(option); close(); }}
          >
            <span className="theme-swatch" aria-hidden="true" style={{ background: option.canvas }}>
              <span style={{ background: option.accent }} />
              <span style={{ background: option.keyword }} />
            </span>
            {option.name}
            {theme.id === option.id && <Check size={16} />}
          </button>
        ))}
      </div>
    </div>
  );
}

export default function Header({ theme, onThemeChange }) {
  const guide = useRef(null);
  return (
    <header className="topbar">
      <div className="topbar-inner">
        <h1 className="brand">
          <span className="brand-mark"><Braces size={22} strokeWidth={2.4} /></span>
          <span className="brand-copy">MiniJava<small>Online compiler</small></span>
        </h1>
        <div className="header-actions">
          <ThemePicker theme={theme} onChange={onThemeChange} />
          <button className="header-button guide-trigger" type="button" aria-haspopup="dialog"
            onClick={() => guide.current.showModal()}>
            <BookOpen size={17} /> Language guide
          </button>
        </div>
      </div>
      <dialog className="language-guide" ref={guide} aria-labelledby="guide-title"
        onClick={event => { if (event.target === event.currentTarget) guide.current.close(); }}>
        <div>
          <div className="guide-heading">
            <h2 id="guide-title"><BookOpen size={19} /> MiniJava language guide</h2>
            <button className="icon-button" type="button" aria-label="Close language guide"
              onClick={() => guide.current.close()}><X size={18} /></button>
          </div>
          <dl className="language-rules">
            <div>
              <dt>Values and operators</dt>
              <dd>Use <code>int</code> for arithmetic and comparisons, and <code>boolean</code> for logic. Equality compares two values of the same type. <code>&&</code> and <code>||</code> skip the right operand when the left decides the result.</dd>
            </div>
            <div>
              <dt>Conditions and loops</dt>
              <dd>Use a boolean condition in parentheses and a body in braces with <code>if</code>, <code>else if</code>, and <code>while</code>.</dd>
            </div>
            <div>
              <dt>Blocks and output</dt>
              <dd>Declare variables with an initial value. A name declared inside braces stays in that block. Use <code>print(value);</code> to display an integer or boolean.</dd>
            </div>
          </dl>
        </div>
      </dialog>
    </header>
  );
}
