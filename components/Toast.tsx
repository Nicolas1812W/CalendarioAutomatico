/* Aviso inferior (snackbar) con acción opcional como "Deshacer". */
import React, { useEffect, useRef, useState } from 'react';
import { ToastMsg, onToast } from '../lib/store';

export function Toast({ lifted }: { lifted: boolean }) {
  const [msg, setMsg] = useState<ToastMsg | null>(null);
  const [show, setShow] = useState(false);
  const timer = useRef<number | undefined>(undefined);

  useEffect(() => onToast(t => {
    setMsg(t);
    setShow(true);
    clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setShow(false), t.action ? 5000 : 2600);
  }), []);

  return (
    <div className={'toast' + (show ? ' show' : '') + (lifted ? ' lifted' : '')} role="status" aria-live="polite">
      {msg && (
        <>
          <span key={msg.id} className="toast-txt">{msg.text}</span>
          {msg.action && (
            <button type="button" className="toast-act rp" onClick={() => { msg.action!.run(); setShow(false); }}>{msg.action.label}</button>
          )}
        </>
      )}
    </div>
  );
}
