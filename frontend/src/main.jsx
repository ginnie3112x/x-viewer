import React, { useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { AlertTriangle, CheckCircle2, Download, FileText, Info, UploadCloud } from 'lucide-react';
import './styles.css';

const API = import.meta.env.VITE_API_URL || '';

function App() {
  const [data, setData] = useState(null);
  const [file, setFile] = useState(null);
  const [dragging, setDragging] = useState(false);
  const [tab, setTab] = useState('document');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [annotate, setAnnotate] = useState(false);

  async function upload(selectedFile, withBtIds = annotate) {
    if (!selectedFile) return;
    setBusy(true); setError(''); setFile(selectedFile);
    try {
      const body = new FormData(); body.append('file', selectedFile);
      const response = await fetch(`${API}/api/invoice/upload?annotateBtIds=${withBtIds}`, { method: 'POST', body });
      const json = await response.json();
      if (!response.ok) throw new Error(json.error || 'Die Datei konnte nicht verarbeitet werden.');
      setData(json); setTab('document');
    } catch (e) { setError(e.message || 'Backend nicht erreichbar.'); }
    finally { setBusy(false); }
  }

  async function exportPdf() {
    if (!file) return;
    setBusy(true); setError('');
    try {
      const body = new FormData(); body.append('file', file);
      const response = await fetch(`${API}/api/invoice/pdf`, { method: 'POST', body });
      if (!response.ok) { const result = await response.json(); throw new Error(result.error || 'PDF konnte nicht erstellt werden.'); }
      const blob = await response.blob(); const url = URL.createObjectURL(blob);
      const link = document.createElement('a'); link.href = url;
      link.download = `${(file.name || 'rechnung.xml').replace(/\.xml$/i, '')}.pdf`;
      link.click(); URL.revokeObjectURL(url);
    } catch (e) { setError(e.message || 'PDF-Export fehlgeschlagen.'); }
    finally { setBusy(false); }
  }

  function reset() { setData(null); setFile(null); setError(''); }
  const validation = data?.validation;
  const errors = validation?.errors || [];
  const fieldErrors = useMemo(() => errors.filter(item => item.field), [errors]);

  return <main className="app">
    <header className="topbar">
      <button className="brand" onClick={reset}><span className="brandmark"><FileText size={20}/></span><b>X-Viewer</b><span className="brand-sub">E-Rechnung verstehen</span></button>
      {data && <nav className="tabs">
        <button className={tab === 'document' ? 'active' : ''} onClick={() => setTab('document')}>Rechnung</button>
        <button className={tab === 'fields' ? 'active' : ''} onClick={() => { setTab('fields'); if (!annotate) { setAnnotate(true); upload(file, true); } }}>BT-/BG-Daten</button>
        <button className={tab === 'validation' ? 'active' : ''} onClick={() => setTab('validation')}>Prüfung <span className="tab-count">{errors.length}</span></button>
      </nav>}
      <button className="export" disabled={!data || busy} onClick={exportPdf}><Download size={17}/>{busy ? 'Bitte warten…' : 'PDF herunterladen'}</button>
    </header>

    {error && <div className="error-toast" role="alert"><AlertTriangle size={18}/>{error}<button onClick={() => setError('')}>Schließen</button></div>}
    {!data ? <section className="uploadShell"><div className={`dropzone ${dragging ? 'dragging' : ''} ${busy ? 'busy' : ''}`}
      onDragOver={e => { e.preventDefault(); setDragging(true); }} onDragLeave={() => setDragging(false)}
      onDrop={e => { e.preventDefault(); setDragging(false); upload(e.dataTransfer.files[0]); }}>
      <div className="uploadIcon"><UploadCloud size={34}/></div><p className="eyebrow">XRECHNUNG · UBL · CII</p><h1>{busy ? 'Rechnung wird analysiert…' : 'Rechnung sicher ansehen'}</h1>
      <p>Ziehe eine XML-Rechnung hierher. Sie wird direkt verarbeitet und nicht gespeichert.</p>
      <label className="fileButton">{busy ? 'Verarbeitung läuft' : 'XML-Datei auswählen'}<input type="file" accept=".xml,application/xml,text/xml" disabled={busy} onChange={e => upload(e.target.files[0])}/></label>
      <span>UBL oder CII XML · maximal 10 MB</span>
    </div></section> : <>
      {tab === 'document' && <section className="document-shell">
        <div className="document-toolbar"><div><span className="status-dot"/><b>{data.invoice.kind}</b><span>{data.invoice.fileName}</span></div><button className="quiet" onClick={reset}>Andere Datei öffnen</button></div>
        <div className="preview-frame"><iframe title="Rechnungsvorschau" srcDoc={data.html} sandbox="" /></div>
      </section>}
      {tab === 'fields' && <section className="fields-layout">
        <div className="fields-heading"><div><p className="eyebrow">DATENMODELL</p><h1>Geschäftsbegriffe</h1><p>Die Vorschau enthält die von Phlox gelesenen BTs und BGs. Mit der Maus über eine Kennung fahren, um die Bedeutung zu sehen.</p></div><label className="toggle"><input type="checkbox" checked={annotate} onChange={e => { setAnnotate(e.target.checked); upload(file, e.target.checked); }}/> BT-Nummern in der Vorschau</label></div>
        <div className="fields-preview"><iframe title="BT- und BG-Ansicht" srcDoc={data.html} sandbox="" /></div>
      </section>}
      {tab === 'validation' && <ValidationPanel validation={validation} warnings={data.warnings || []} errors={fieldErrors}/>}
    </>}
  </main>
}

function ValidationPanel({ validation, warnings, errors }) {
  const state = validation?.status || 'unavailable';
  const ok = state === 'valid';
  const pending = state === 'unsupported' || state === 'unavailable';
  return <section className="validation-page">
    <p className="eyebrow">XRECHNUNG 3.0.2</p><h1>Validierung</h1>
    <div className={`validation-summary ${ok ? 'valid' : pending ? 'pending' : 'invalid'}`}>
      {ok ? <CheckCircle2 size={24}/> : <AlertTriangle size={24}/>}
      <div><b>{validation?.message || 'Kein Prüfergebnis verfügbar'}</b><p>{validation?.ruleset ? `Regelsatz: ${validation.ruleset}` : 'Das Ergebnis wird nicht als gültig ausgegeben, wenn kein passender Regelsatz verfügbar ist.'}</p></div>
    </div>
    {errors.length > 0 && <><h2>Fehler im Dokument <span>{errors.length}</span></h2><div className="issue-list">{errors.map((item, index) => <article className="issue error" key={`${item.code}-${index}`}><div className="issue-mark"><AlertTriangle size={17}/></div><div><div className="issue-title">{item.code || 'Validierungsfehler'}{item.field && <code>{item.field}</code>}</div><p>{item.message}</p>{item.location && <small>Position: {item.location}</small>}</div></article>)}</div></>}
    {warnings.length > 0 && <><h2>Hinweise beim Einlesen <span>{warnings.length}</span></h2><div className="issue-list">{warnings.map((item, index) => <article className="issue warning" key={index}><div className="issue-mark"><Info size={17}/></div><div><div className="issue-title">XML-/Reader-Hinweis</div><p>{item.message}</p></div></article>)}</div></>}
    {ok && errors.length === 0 && <div className="empty-success"><CheckCircle2 size={22}/><div><b>Keine Fehler gefunden</b><p>Die Datei besteht die aktiven XRechnung-Prüfungen dieses Regelsatzes.</p></div></div>}
    {errors.length === 0 && warnings.length === 0 && !ok && <div className="empty-info"><Info size={21}/><p>Für dieses Dokument wurde kein abschließendes XRechnung-Prüfergebnis erzeugt.</p></div>}
    <p className="disclaimer">Ein erfolgreicher Test gegen einen Regelsatz ist keine Rechts- oder Zahlungsfreigabe. Die verwendete Regelversion wird oben angezeigt.</p>
  </section>
}

createRoot(document.getElementById('root')).render(<App/>);
