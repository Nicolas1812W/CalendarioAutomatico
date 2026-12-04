/* Estilos de la app (Material 3, tipografía Roboto Flex). Van en un módulo para funcionar igual en AI Studio y en Vite. */
export const STYLES = String.raw`
:root{
  --bg:#ffffff; --surface:#ffffff; --surface-2:#f3f4f7; --surface-3:#e8e9ee; --border:#e7e8ec;
  --text:#121316; --muted:#6e727d; --accent:#121316; --on-accent:#ffffff;
  --inv-bg:#2c2d31; --inv-fg:#f2f2f5; --inv-act:#a9c3ff;
  --work-bg:#eaf0fa; --work-fg:#2f5592;
  --night-bg:#e3e6f3; --night-fg:#2f3b66;
  --rest-bg:#e9f4ed; --rest-fg:#2f6b49; --rest-bd:#6ea583;
  --extra-bg:#e4f2f1; --extra-fg:#2b6766; --extra-bd:#5c9b9a;
  --ot-bg:#fbeae8; --ot-fg:#a8443b;
  --today:#121316; --danger:#b3423a; --danger-c:#fbeae8;
  --shadow:0 12px 40px rgba(0,0,0,.12),0 2px 8px rgba(0,0,0,.06);
  --cell-h:46px; --cell-dn:14.5px; --cell-lbl:9.5px; --cell-gap:4px; --cell-r:12px;
  --e-std:cubic-bezier(.2,0,0,1); --e-dec:cubic-bezier(.05,.7,.1,1); --e-acc:cubic-bezier(.3,0,.8,.15); --e-spring:cubic-bezier(.34,1.32,.64,1);
  --sat:env(safe-area-inset-top,0px); --sab:env(safe-area-inset-bottom,0px);
}
html[data-mode=dark]{
  color-scheme:dark;
  --bg:#000000; --surface:#0d0d0f; --surface-2:#17171a; --surface-3:#222226; --border:#1e1e22;
  --text:#f4f4f6; --muted:#8b8d96; --accent:#f4f4f6; --on-accent:#000000;
  --inv-bg:#e6e6ea; --inv-fg:#17171a; --inv-act:#2f5592;
  --work-bg:#111a29; --work-fg:#9fb7e0;
  --night-bg:#141728; --night-fg:#b8c0e0;
  --rest-bg:#0f1c15; --rest-fg:#8cc4a2; --rest-bd:#3f7a57;
  --extra-bg:#0e1d1d; --extra-fg:#86c3c1; --extra-bd:#3d7978;
  --ot-bg:#251210; --ot-fg:#e8968d;
  --today:#f4f4f6; --danger:#e8968d; --danger-c:#251210;
  --shadow:0 12px 40px rgba(0,0,0,.85),0 0 0 1px #1e1e22;
}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{margin:0;min-height:100%;background:var(--bg);color:var(--text);transition:background-color .35s var(--e-std),color .35s var(--e-std)}
body{font-family:"Roboto Flex",Roboto,"Google Sans",system-ui,-apple-system,"Segoe UI",sans-serif;font-size:16px;line-height:1.4;
  -webkit-text-size-adjust:100%;overscroll-behavior-y:none;-webkit-user-select:none;user-select:none;font-optical-sizing:auto;-webkit-font-smoothing:antialiased}
input,textarea{-webkit-user-select:text;user-select:text}
button{font:inherit;color:inherit;cursor:pointer;touch-action:manipulation;border:0;background:none;padding:0}
svg{fill:currentColor;flex:none}
h1,h2,h3,h4,p{margin:0}
.muted{color:var(--muted)} .small{font-size:13px}

/* ---------- Onda táctil ---------- */
.rp{position:relative;overflow:hidden;isolation:isolate}
.ripple{position:absolute;border-radius:50%;background:currentColor;opacity:.14;transform:scale(0);pointer-events:none;z-index:-1;animation:ripple .55s var(--e-dec) forwards;transition:opacity .4s linear}
.ripple.out{opacity:0}
@keyframes ripple{to{transform:scale(1)}}

/* ---------- Encabezado ---------- */
.top{position:sticky;top:0;z-index:20;padding:calc(var(--sat) + 10px) 12px 2px 18px;
  background:color-mix(in srgb,var(--bg) 88%,transparent);-webkit-backdrop-filter:blur(18px) saturate(1.4);backdrop-filter:blur(18px) saturate(1.4)}
.top-row{display:flex;align-items:center;gap:2px;max-width:560px;margin:0 auto}
.title-btn{flex:1;min-width:0;text-align:left;min-height:52px;display:flex;flex-direction:column;justify-content:center;border-radius:14px}
.title-btn .mt{font-size:30px;font-weight:720;letter-spacing:-.025em;line-height:1.05;font-variation-settings:"opsz" 48;animation:rise .42s var(--e-dec)}
.title-btn .yt{font-size:14px;color:var(--muted);font-weight:560;display:flex;align-items:center;gap:4px;margin-top:2px}
.saved{font-size:12px;font-weight:600;color:var(--rest-fg);opacity:0;transform:translateX(-4px);transition:opacity .3s,transform .4s var(--e-dec);margin-left:6px}
.saved.show{opacity:1;transform:none}
.icon-btn{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;flex:none;color:var(--text);transition:transform .2s var(--e-spring)}
.icon-btn:active{transform:scale(.9)}
.icon-btn.danger{color:var(--danger)}
.today-btn{height:38px;padding:0 16px;border-radius:19px;border:1px solid var(--border);font-size:14px;font-weight:600;margin-left:4px;transition:transform .2s var(--e-spring)}
.today-btn:active{transform:scale(.94)}
.months{position:relative;display:flex;gap:2px;overflow-x:auto;scrollbar-width:none;padding:8px 6px 8px;margin:0 -12px 0 -18px;max-width:none}
.months::-webkit-scrollbar{display:none}
.mchip{flex:none;position:relative;z-index:1;min-height:40px;min-width:52px;padding:0 13px;border-radius:20px;font-weight:600;font-size:14px;color:var(--muted);transition:color .3s var(--e-std)}
.mchip.active{color:var(--on-accent)}
.mchip-ind{position:absolute;left:0;top:8px;height:40px;border-radius:20px;background:var(--accent);transition:transform .5s var(--e-spring),width .5s var(--e-spring);will-change:transform}
.mchip .dot{position:absolute;top:7px;right:8px;width:5px;height:5px;border-radius:50%;background:var(--rest-bd)}

main{width:100%;max-width:560px;margin:0 auto;padding:4px 12px calc(var(--sab) + 110px)}

/* ---------- Aviso de hoy ---------- */
.flow{display:flex;align-items:center;gap:12px;width:100%;text-align:left;padding:12px 14px;border-radius:18px;background:var(--surface-2);margin:6px 0 12px;animation:rise .5s var(--e-dec)}
.flow.static{animation:none}
.flow-ic{width:38px;height:38px;border-radius:12px;display:grid;place-items:center;font-size:18px;font-weight:700;flex:none}
.flow-ic.work{background:var(--work-bg);color:var(--work-fg)} .flow-ic.rest{background:var(--rest-bg);color:var(--rest-fg)}
.flow-txt{display:flex;flex-direction:column;min-width:0}
.flow-txt b{font-size:14.5px;font-weight:620} .flow-txt small{font-size:12.5px;color:var(--muted)}

/* ---------- Calendario ---------- */
.weekdays{display:grid;grid-template-columns:repeat(7,1fr);gap:var(--cell-gap);padding:0 2px 6px;font-size:12px;font-weight:650;color:var(--muted);text-align:center;letter-spacing:.04em}
.weekdays .we{opacity:.7}
.pager-wrap{overflow:hidden;touch-action:pan-y;margin:0 -2px}
.pager-track{display:flex;width:300%;transform:translate3d(-33.3333%,0,0);will-change:transform}
.pager-page{width:33.3333%;padding:0 2px}
.grid{display:grid;grid-template-columns:repeat(7,1fr);gap:var(--cell-gap)}
.cell{height:var(--cell-h);border-radius:var(--cell-r);background:var(--surface-2);color:var(--text);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:1px;
  position:relative;overflow:hidden;isolation:isolate;
  transition:transform .22s var(--e-spring),background-color .35s var(--e-std),color .35s var(--e-std),height .35s var(--e-std),border-radius .35s var(--e-std)}
.pager .cell{animation:cell-in .5s var(--e-dec) both;animation-delay:calc(var(--i,0) * 6ms)}
.cell:active{transform:scale(.92)}
.cell .dn{font-size:var(--cell-dn);font-weight:640;line-height:1;font-variant-numeric:tabular-nums;transition:font-size .3s var(--e-std)}
.cell .lbl{font-size:var(--cell-lbl);font-weight:600;line-height:1.1;opacity:.92;white-space:nowrap;transition:font-size .3s var(--e-std)}
.cell.work{background:var(--work-bg);color:var(--work-fg);box-shadow:var(--work-glow,none)}
.cell.work.night{background:var(--night-bg);color:var(--night-fg);box-shadow:var(--night-glow,none)}
.cell.rest{background:var(--rest-bg);color:var(--rest-fg);box-shadow:var(--rest-glow,none)}
.cell.extra{background:var(--extra-bg);color:var(--extra-fg);box-shadow:var(--extra-glow,inset 0 0 0 1.5px var(--extra-bd))}
.cell.ot{background:var(--ot-bg);color:var(--ot-fg);box-shadow:var(--ot-glow,none)}
.cell.off{opacity:.38}
.cell.none{background:transparent;color:var(--muted)}
.cell.out{background:transparent;color:var(--muted);opacity:.32;animation:none}
.cell.today::after{content:"";position:absolute;inset:0;border-radius:inherit;border:2px solid var(--today);animation:ring .6s var(--e-spring) both;pointer-events:none}
.start-mark{position:absolute;top:0;left:0;width:0;height:0;border-top:11px solid currentColor;border-right:11px solid transparent;opacity:.85}
.edit-mark{position:absolute;top:5px;right:5px;width:5px;height:5px;border-radius:50%;background:currentColor}
.note-dot{position:absolute;bottom:4px;right:5px;width:4px;height:4px;border-radius:50%;background:currentColor;opacity:.8}
.shift-mark{position:absolute;top:2px;right:4px;font-size:9px;font-style:normal;font-weight:700}

.legend{display:flex;flex-wrap:wrap;gap:6px 14px;justify-content:center;font-size:12px;color:var(--muted);margin:14px 0 12px}
.legend span{display:flex;align-items:center;gap:6px}
.sq{width:11px;height:11px;border-radius:4px;flex:none;display:inline-block}
.sq.work{background:var(--work-bd,var(--work-fg))} .sq.night{background:var(--night-bd,var(--night-fg))} .sq.rest{background:var(--rest-bd,var(--rest-fg))}
.sq.extra{background:var(--extra-bd,var(--extra-fg))} .sq.ot{background:var(--ot-bd,var(--ot-fg))} .sq.dark{background:var(--text)}

.card{background:var(--surface-2);border-radius:22px;padding:14px 14px 16px}
.stats-h{display:flex;align-items:center;justify-content:space-between;font-weight:640;font-size:14.5px;margin-bottom:10px;gap:10px}
.stats-row{display:grid;grid-template-columns:repeat(5,1fr);text-align:center}
.stats-row b{display:block;font-size:21px;font-weight:700;font-variant-numeric:tabular-nums;animation:rise .45s var(--e-dec)}
.stats-row span{font-size:11.5px;color:var(--muted)}
.c-work{color:var(--work-fg)} .c-rest{color:var(--rest-fg)} .c-extra{color:var(--extra-fg)} .c-ot{color:var(--ot-fg)}
.foot{text-align:center;font-size:12px;color:var(--muted);margin-top:14px}

/* ---------- Botón flotante ---------- */
.fab{position:fixed;right:16px;bottom:calc(var(--sab) + 18px);z-index:30;height:56px;padding:0 20px 0 16px;border-radius:18px;background:var(--accent);color:var(--on-accent);
  display:flex;align-items:center;gap:10px;font-weight:620;font-size:15px;box-shadow:var(--shadow);
  transition:transform .45s var(--e-spring),opacity .25s var(--e-std)}
.fab:active{transform:scale(.94)}
.fab.hidden{transform:translateY(24px) scale(.7);opacity:0;pointer-events:none}

/* ---------- Hojas inferiores ---------- */
.backdrop{position:fixed;inset:0;z-index:40;background:rgba(0,0,0,.42);opacity:0;pointer-events:none;transition:opacity .3s var(--e-std)}
.backdrop.open{opacity:1;pointer-events:auto}
.sheet{position:fixed;left:0;right:0;bottom:0;z-index:41;max-width:560px;margin:0 auto;max-height:92dvh;display:flex;flex-direction:column;
  background:var(--surface);border-radius:28px 28px 0 0;box-shadow:var(--shadow);transform:translate3d(0,100%,0);transition:transform .26s var(--e-acc);will-change:transform}
.sheet.open{transform:none;transition:transform .48s var(--e-dec)}
.sheet.tall{height:92dvh}
.sheet-drag{touch-action:none;padding:0 14px 0 20px;flex:none}
.grabber{width:36px;height:4px;border-radius:2px;background:var(--surface-3);margin:10px auto 4px}
.sheet-top{display:flex;align-items:flex-start;gap:8px;padding:4px 0 8px}
.sheet-title{flex:1;min-width:0;padding-top:8px}
.sheet-title h3{font-size:20px;font-weight:660;letter-spacing:-.01em;line-height:1.2}
.sheet-title p{margin-top:4px}
.sheet-body{flex:1;overflow-y:auto;overscroll-behavior:contain;padding:4px 20px calc(var(--sab) + 22px);-webkit-overflow-scrolling:touch}
.sheet-content{animation:fade-up .36s var(--e-dec)}
.ptabs{position:relative;display:grid;grid-template-columns:repeat(var(--n),1fr);margin:0 -14px 0 -20px;border-bottom:1px solid var(--border)}
.ptabs button{height:46px;font-size:13.5px;font-weight:600;color:var(--muted);transition:color .3s}
.ptabs button.active{color:var(--text)}
.ptab-ind{position:absolute;left:0;bottom:-1px;height:3px;width:calc(100% / var(--n));transform:translateX(calc(var(--i) * 100%));transition:transform .45s var(--e-spring);display:flex;justify-content:center}
.ptab-ind::before{content:"";width:34px;height:3px;border-radius:3px 3px 0 0;background:var(--accent)}
.tab-pane{padding-top:6px}
.tab-pane.from-right{animation:in-r .38s var(--e-dec)}
.tab-pane.from-left{animation:in-l .38s var(--e-dec)}

/* ---------- Formularios ---------- */
.label{font-size:12.5px;font-weight:680;color:var(--muted);text-transform:uppercase;letter-spacing:.06em;margin:20px 0 9px}
.field{display:flex;flex-direction:column;gap:6px;margin-top:12px}
.field>span{font-size:13px;color:var(--muted);font-weight:560}
.field input,.field textarea{font:inherit;font-size:16px;color:var(--text);background:var(--surface-2);border:1.5px solid transparent;border-radius:14px;padding:0 14px;height:52px;width:100%;
  transition:border-color .25s,background .25s;outline:none;-webkit-appearance:none;appearance:none}
.field textarea{height:auto;min-height:86px;padding:12px 14px;resize:vertical}
.field textarea.mono{min-height:170px;font-family:ui-monospace,monospace;font-size:13px}
.field input:focus,.field textarea:focus{border-color:var(--accent);background:var(--surface)}
.row2{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.row2 .field{margin-top:12px}
.note{font-size:13px;color:var(--muted);margin-top:10px;line-height:1.45}
.hours-out{font-size:13.5px;color:var(--muted);margin-top:10px}
.hours-out b{color:var(--text);font-size:16px}

.seg{position:relative;display:grid;grid-auto-flow:column;grid-auto-columns:1fr;padding:4px;background:var(--surface-2);border-radius:999px;isolation:isolate}
.seg button{position:relative;z-index:1;min-height:42px;border-radius:999px;font-size:14px;font-weight:600;color:var(--muted);transition:color .3s var(--e-std);padding:0 6px;white-space:nowrap}
.seg button.active{color:var(--text)}
.seg-thumb{position:absolute;z-index:0;top:4px;bottom:4px;left:4px;width:calc((100% - 8px) / var(--n));transform:translateX(calc(var(--i) * 100%));
  background:var(--surface);border-radius:999px;box-shadow:0 1px 3px rgba(0,0,0,.12),0 1px 1px rgba(0,0,0,.04);transition:transform .45s var(--e-spring)}
html[data-mode=dark] .seg-thumb{background:var(--surface-3);box-shadow:none}
.seg.mini{padding:3px}
.seg.mini button{min-height:30px;font-size:12.5px;padding:0 12px}
.seg.mini .seg-thumb{top:3px;bottom:3px;left:3px;width:calc((100% - 6px) / var(--n))}

.day-sub{display:flex;flex-direction:column;gap:6px;margin-bottom:12px}
.pill{align-self:flex-start;font-size:13px;font-weight:620;padding:6px 12px;border-radius:999px;background:var(--surface-2)}
.pill.work{background:var(--work-bg);color:var(--work-fg)} .pill.night{background:var(--night-bg);color:var(--night-fg)}
.pill.rest{background:var(--rest-bg);color:var(--rest-fg)} .pill.extra{background:var(--extra-bg);color:var(--extra-fg)}
.pill.ot{background:var(--ot-bg);color:var(--ot-fg)} .pill.off{color:var(--muted)}
.start-card{display:flex;align-items:center;gap:12px;width:100%;text-align:left;padding:12px 14px;border-radius:18px;border:1.5px dashed var(--surface-3);transition:border-color .3s,background .3s}
.start-card .ic{width:40px;height:40px;border-radius:13px;background:var(--surface-2);display:grid;place-items:center;flex:none;transition:background .3s,color .3s}
.start-card b{display:block;font-size:14.5px;font-weight:620} .start-card small{font-size:12.5px;color:var(--muted)}
.start-card.on{border-style:solid;border-color:var(--accent)}
.start-card.on .ic{background:var(--accent);color:var(--on-accent)}
.mode-body{animation:fade-up .34s var(--e-dec)}
.type-grid{display:grid;grid-template-columns:1fr 1fr;gap:8px}
.type-btn{display:flex;align-items:center;gap:8px;min-height:52px;padding:8px 12px;border-radius:14px;background:var(--surface-2);font-size:13.5px;font-weight:560;text-align:left;
  border:1.5px solid transparent;transition:border-color .25s,background .25s,transform .2s var(--e-spring)}
.type-btn:active{transform:scale(.96)}
.type-btn .e{font-size:18px}
.type-btn.active{border-color:var(--extra-bd);background:var(--extra-bg);color:var(--extra-fg)}
.radio-card{display:flex;gap:12px;align-items:flex-start;padding:12px 14px;border-radius:16px;background:var(--surface-2);margin-bottom:8px;border:1.5px solid transparent;transition:border-color .25s,background .25s}
.radio-card input{margin-top:3px;accent-color:var(--accent);width:18px;height:18px;flex:none}
.radio-card b{display:block;font-size:14.5px;font-weight:620} .radio-card small{font-size:12.5px;color:var(--muted)}
.radio-card.active{border-color:var(--accent);background:var(--surface)}
.autosave{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-top:22px}
.autosave span{font-size:12.5px;color:var(--rest-fg);font-weight:560}

.btn{display:inline-flex;align-items:center;justify-content:center;gap:8px;min-height:48px;padding:0 18px;border-radius:16px;font-weight:620;font-size:14.5px;transition:transform .22s var(--e-spring),background .25s}
.btn:active{transform:scale(.96)}
.btn svg{width:20px;height:20px}
.btn-primary{background:var(--accent);color:var(--on-accent);min-width:110px}
.btn-soft{background:var(--surface-2)}
.btn-danger{background:var(--danger);color:#fff}
.btn-danger-soft{background:var(--danger-c);color:var(--danger)}
.btn-block{width:100%;margin-top:12px}
.btn.grow{flex:1}
.btn-grid{display:grid;grid-template-columns:1fr 1fr;gap:8px}
.btn-grid .full{grid-column:1/-1}

.preset-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}
.preset{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;min-height:62px;border-radius:16px;background:var(--surface-2);border:1.5px solid transparent;
  transition:border-color .25s,background .25s,transform .22s var(--e-spring)}
.preset:active{transform:scale(.95)}
.preset b{font-size:17px;font-weight:700} .preset small{font-size:11px;color:var(--muted)}
.preset.active{border-color:var(--accent);background:var(--surface)}
.collapse{display:grid;grid-template-rows:0fr;transition:grid-template-rows .4s var(--e-std),opacity .3s;opacity:0}
.collapse.show{grid-template-rows:1fr;opacity:1}
.collapse-in{overflow:hidden;min-height:0}
.custom-box{display:grid;grid-template-columns:1fr 1fr;gap:10px;padding-top:10px}
.stepper-wrap{display:flex;flex-direction:column;gap:6px;font-size:13px;color:var(--muted);font-weight:560}
.stepper{display:flex;align-items:center;background:var(--surface-2);border-radius:14px;height:50px;overflow:hidden}
.stepper button{width:46px;height:100%;font-size:22px;font-weight:500;color:var(--text)}
.stepper input{flex:1;min-width:0;width:100%;text-align:center;font:inherit;font-size:18px;font-weight:700;border:0;background:transparent;color:var(--text);outline:none;-moz-appearance:textfield}
.stepper input::-webkit-inner-spin-button,.stepper input::-webkit-outer-spin-button{-webkit-appearance:none}
.preview-strip{display:flex;gap:3px;margin-top:14px}
.preview-strip i{flex:1;height:12px;border-radius:4px;animation:pop .4s var(--e-spring) both;animation-delay:calc(var(--i) * 14ms)}
.preview-strip .w{background:var(--work-fg)} .preview-strip .n{background:var(--night-fg)} .preview-strip .r{background:var(--rest-bd)}

.list-row{display:flex;align-items:center;gap:4px;border-radius:16px;margin-bottom:4px;animation:fade-up .3s var(--e-dec)}
.list-main{flex:1;min-width:0;display:flex;align-items:center;gap:12px;text-align:left;padding:10px;border-radius:14px}
.list-main b{display:block;font-size:14px;font-weight:600} .list-main small{display:block;font-size:12.5px;color:var(--muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.empty-msg{padding:20px;text-align:center;color:var(--muted);font-size:13.5px;background:var(--surface-2);border-radius:16px}

.yearnav{display:flex;align-items:center;justify-content:space-between;margin:14px 0 8px}
.yearnav b{font-size:19px;font-weight:700;font-variant-numeric:tabular-nums}
.pop{animation:pop .35s var(--e-spring)}
.month-chips,.month-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:8px}
.month-chips button{display:flex;flex-direction:column;align-items:center;justify-content:center;min-height:56px;border-radius:14px;background:var(--surface-2);font-weight:620;font-size:14px;border:1.5px solid transparent;transition:border-color .25s,background .25s}
.month-chips small{font-size:10.5px;color:var(--muted);font-weight:560}
.month-chips .indep{background:var(--work-bg);color:var(--work-fg)}
.month-chips .inactive{opacity:.6}
.month-chips .sel{border-color:var(--accent)}
.month-grid button{min-height:58px;border-radius:16px;background:var(--surface-2);font-weight:620;font-size:15px;transition:background .25s,color .25s,transform .22s var(--e-spring)}
.month-grid button:active{transform:scale(.94)}
.month-grid button.active{background:var(--accent);color:var(--on-accent)}
.sub-box{margin-top:14px;padding:14px;border-radius:20px;border:1px solid var(--border)}
.sub-title{display:block;font-size:16px;margin-bottom:4px}
.switch-row{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 4px;border-radius:12px;cursor:pointer}
.switch-row b{display:block;font-size:14.5px;font-weight:600} .switch-row small{display:block;font-size:12.5px;color:var(--muted)}
.sw{-webkit-appearance:none;appearance:none;flex:none;width:52px;height:32px;border-radius:16px;background:var(--surface-3);position:relative;cursor:pointer;transition:background .3s var(--e-std);margin:0;outline:none}
.sw::after{content:"";position:absolute;top:8px;left:8px;width:16px;height:16px;border-radius:50%;background:var(--muted);transition:transform .4s var(--e-spring),width .3s,height .3s,top .3s,left .3s,background .3s}
.sw:checked{background:var(--accent)}
.sw:checked::after{transform:translateX(20px);top:4px;left:4px;width:24px;height:24px;background:var(--on-accent)}
.disabled{opacity:.45;pointer-events:none;transition:opacity .3s}
.fade-in{animation:fade-up .35s var(--e-dec)}

.cprev{display:grid;grid-template-columns:repeat(5,1fr);gap:6px}
.cprev .cell{height:54px}
.ctype-grid{display:flex;flex-wrap:wrap;gap:8px}
.ctype{display:flex;align-items:center;gap:8px;min-height:40px;padding:0 14px 0 8px;border-radius:20px;background:var(--surface-2);font-size:13.5px;font-weight:600;border:1.5px solid transparent;transition:border-color .25s,background .25s}
.ctype i{width:24px;height:24px;border-radius:50%;flex:none}
.ctype.active{border-color:var(--accent);background:var(--surface)}
.swatches{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;margin-top:14px}
.swatch{height:58px;border-radius:16px;position:relative;display:flex;align-items:flex-end;justify-content:center;padding-bottom:6px;animation:pop .4s var(--e-spring) both;animation-delay:calc(var(--i) * 25ms);
  transition:transform .25s var(--e-spring)}
.swatch:active{transform:scale(.92)}
.swatch span{font-size:10.5px;font-weight:700;color:#fff;text-shadow:0 1px 3px rgba(0,0,0,.45)}
.swatch.sel::after{content:"✓";position:absolute;top:6px;right:8px;width:22px;height:22px;border-radius:50%;background:rgba(0,0,0,.45);color:#fff;font-size:13px;display:grid;place-items:center;animation:pop .35s var(--e-spring)}
.custom-color{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:12px;padding:10px 12px;border-radius:16px;background:var(--surface-2);font-size:14px;font-weight:560;cursor:pointer}
.custom-color input{width:48px;height:36px;border:0;padding:0;background:none;border-radius:10px;cursor:pointer}

.bars{display:flex;flex-direction:column;gap:6px}
.bar-row{display:grid;grid-template-columns:34px 1fr 54px;align-items:center;gap:8px;font-size:12.5px;color:var(--muted)}
.bar-row.cur{color:var(--text);font-weight:700}
.bar-row .tr{height:10px;border-radius:5px;background:var(--surface-2);overflow:hidden}
.bar-row .fi{height:100%;width:calc(var(--w) * 100%);border-radius:5px;background:var(--work-bd,var(--work-fg));transform-origin:left;animation:grow .7s var(--e-dec) both;animation-delay:calc(var(--i) * 30ms)}
.bar-row .v{text-align:right;font-variant-numeric:tabular-nums}

.info-line{display:flex;gap:10px;align-items:flex-start;font-size:13.5px;padding:10px 12px;border-radius:14px;background:var(--surface-2);margin-bottom:8px;line-height:1.45}
.ok{color:var(--rest-fg);font-weight:700}
.size-row{display:flex;align-items:center;gap:12px}
.size-row .a-small{font-size:12px;font-weight:700;color:var(--muted)} .size-row .a-big{font-size:20px;font-weight:700;color:var(--muted)}
.size-row input{flex:1;accent-color:var(--accent);height:28px}

/* ---------- Aviso inferior ---------- */
.toast{position:fixed;left:16px;right:16px;bottom:calc(var(--sab) + 16px);z-index:60;max-width:520px;margin:0 auto;display:flex;align-items:center;gap:12px;
  padding:6px 8px 6px 16px;min-height:50px;border-radius:14px;background:var(--inv-bg);color:var(--inv-fg);font-size:14px;box-shadow:var(--shadow);
  transform:translate3d(0,calc(100% + 40px),0);opacity:0;pointer-events:none;transition:transform .45s var(--e-dec),opacity .25s,bottom .4s var(--e-std)}
.toast.show{transform:none;opacity:1;pointer-events:auto}
.toast.lifted{bottom:calc(var(--sab) + 86px)}
.toast-txt{flex:1;animation:fade-up .3s var(--e-dec)}
.toast-act{color:var(--inv-act);font-weight:700;padding:10px 12px;border-radius:10px}

/* ---------- Animaciones ---------- */
@keyframes rise{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}
@keyframes fade-up{from{opacity:0;transform:translateY(12px)}to{opacity:1;transform:none}}
@keyframes cell-in{from{opacity:0;transform:scale(.86)}to{opacity:1;transform:none}}
@keyframes ring{from{opacity:0;transform:scale(1.25)}to{opacity:1;transform:none}}
@keyframes pop{from{opacity:0;transform:scale(.6)}to{opacity:1;transform:none}}
@keyframes grow{from{transform:scaleX(0)}to{transform:none}}
@keyframes in-r{from{opacity:0;transform:translateX(28px)}to{opacity:1;transform:none}}
@keyframes in-l{from{opacity:0;transform:translateX(-28px)}to{opacity:1;transform:none}}
@media (prefers-reduced-motion:reduce){
  *,*::before,*::after{animation-duration:.01ms!important;animation-delay:0s!important;transition-duration:.01ms!important}
}
@media (min-width:600px){ .title-btn .mt{font-size:34px} }
`;
