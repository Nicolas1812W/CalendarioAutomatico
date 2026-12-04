/* Hoja inferior animada. Se cierra deslizando hacia abajo, tocando el fondo o con el botón Atrás. */
import React, { ReactNode, useEffect, useLayoutEffect, useRef, useState } from 'react';

interface Props {
  open: boolean;
  onClose: () => void;
  onExited: () => void;
  head: ReactNode;
  children: ReactNode;
  tall?: boolean;
  contentKey?: string;
}

interface Drag { y0: number; dy: number; lastY: number; lastT: number; v: number; active: boolean }

export function Sheet({ open, onClose, onExited, head, children, tall, contentKey }: Props) {
  const ref = useRef<HTMLDivElement>(null);
  const backdrop = useRef<HTMLDivElement>(null);
  const [shown, setShown] = useState(false);
  const drag = useRef<Drag | null>(null);
  const exitRef = useRef(onExited);
  exitRef.current = onExited;

  useLayoutEffect(() => {
    if (open) {
      void ref.current?.offsetHeight; // fija la posición inicial para que la entrada se anime
      setShown(true);
      return;
    }
    setShown(false);
    const t = setTimeout(() => exitRef.current(), 300);
    return () => clearTimeout(t);
  }, [open]);

  const bodyRef = useRef<HTMLDivElement>(null);
  useLayoutEffect(() => {
    if (bodyRef.current) bodyRef.current.scrollTop = 0;
  }, [contentKey]);

  useEffect(() => {
    if (!open) return;
    const prev = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => { document.body.style.overflow = prev; };
  }, [open]);

  const onDown = (e: React.PointerEvent) => {
    if (e.button || (e.target as HTMLElement).closest('button,input,textarea,select,a')) return;
    drag.current = { y0: e.clientY, dy: 0, lastY: e.clientY, lastT: performance.now(), v: 0, active: false };
  };
  const onMove = (e: React.PointerEvent) => {
    const d = drag.current, el = ref.current;
    if (!d || !el) return;
    const dy = e.clientY - d.y0;
    if (!d.active) {
      if (dy < -6) { drag.current = null; return; }
      if (dy < 6) return;
      d.active = true;
      (e.currentTarget as Element).setPointerCapture(e.pointerId);
      el.style.transition = 'none';
    }
    const now = performance.now();
    d.v = (e.clientY - d.lastY) / Math.max(1, now - d.lastT);
    d.lastY = e.clientY;
    d.lastT = now;
    d.dy = Math.max(0, dy);
    el.style.transform = `translate3d(0,${d.dy}px,0)`;
    if (backdrop.current) backdrop.current.style.opacity = String(Math.max(0, 1 - d.dy / el.offsetHeight));
  };
  const onUp = () => {
    const d = drag.current, el = ref.current;
    drag.current = null;
    if (!d?.active || !el) return;
    el.style.transition = '';
    el.style.transform = '';
    if (backdrop.current) backdrop.current.style.opacity = '';
    if (d.dy > 110 || d.v > 0.65) onClose();
  };

  return (
    <>
      <div ref={backdrop} className={'backdrop' + (shown ? ' open' : '')} onClick={onClose} />
      <div ref={ref} className={'sheet' + (tall ? ' tall' : '') + (shown ? ' open' : '')} role="dialog" aria-modal="true">
        <div className="sheet-drag" onPointerDown={onDown} onPointerMove={onMove} onPointerUp={onUp} onPointerCancel={onUp}>
          <div className="grabber" />
          {head}
        </div>
        <div className="sheet-body" ref={bodyRef}>
          <div className="sheet-content" key={contentKey}>{children}</div>
        </div>
      </div>
    </>
  );
}
