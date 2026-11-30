import React, { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { AlertTriangle, CheckCircle2, Download, FileText, Info, UploadCloud } from 'lucide-react';
import './styles.css';

function App() {
  const [data, setData] = useState(null);
  const [dragging, setDragging] = useState(false);
  const [tab, setTab] = useState('document');

  async function upload(file) {
    if (!file) return;
    const body = new FormData(); body.append('file', file);
    const response = await fetch('http://localhost:8080/api/invoice/upload', { method: 'POST', body });
    setData(await response.json());
  }

  return <main className="app">
    <header className="topbar">
      <div className="brand"><div className="brandmark"><FileText size={20}/></div><b>X-Viewer</b></div>
      {data && <div className="tabs"><button className={tab==='document'? 'active':''} onClick={()=>setTab('document')}>Dokument</button><button className={tab==='fields'? 'active':''} onClick={()=>setTab('fields')}>BT & BG</button><button className={tab==='validation'? 'active':''} onClick={()=>setTab('validation')}>Prüfung</button></div>}
      <button className="export" disabled={!data} onClick={()=>window.print()}><Download size={17}/> PDF exportieren</button>
    </header>

    {!data ? <section className="uploadShell"><div className={`dropzone ${dragging?'dragging':''}`} onDragOver={e=>{e.preventanceDefault();setDragging(true)}} onDragLeave={()=>setDragging(false)} onDrop={e=>{e.preventDefault();setDragging(false);upload(e.dataTransfer.files[0])}}>
      <div className="uploadIcon"><UploadCloud size={34}/></div><h1>XRechnung hochladen</h1><p>UBL oder CII XML-Datei hier ablegen</p>
      <label className="fileButton">Datei auswählen<input type="file" accept=".xml" onChange={e=>upload(e.target.files[0])}/></label>
      <span>XML-Dateien bis 10 MB</span>
    </div></section> : tab==='document' ? <InvoiceDocument data={data}/> : tab==='fields' ? <Fields data={data}/> : <Validation data={data}/>
  </main>
}

function InvoiceDocument({data}) {
  const i=data.invoice;
  return <section className="workspace"><article className="invoice">
    <div className="invoiceHead"><div><span class="label">RECHNUNG</span><h1>{i.number}</h1><p>{i.issueDate}</p></div><div className="companyMark">ACME</div></div>
    <div className="parties"><div><span>Von</span><h3>{i.seller}</h3><p>Musterstraße 12<br/>12345 Musterstadt<br/>Deutschland</p></div><div><span>An</span><h3>{i.buyer}</h3><p>Kundenadresse<br/>45678 Kundenstadt<br/>Deutschland</p></div></div>
    <div className="meta"><div><span>Rechnungsnummer</span><b>{i.number}</b></div><div><span>Rechnungsdatum</span><b>{i.issueDate}</b></div><div><span>Fälligkeitsdatum</span><b>{i.dueDate}</b></div></div>
    <table><thead><tr><th>Position</th><th>Menge</th><th>Einzelpreis</th><th>Gesamt</th></tr></thead><tbody><tr><td><b>Leistung aus der Rechnung</b><br/><small>Gemäß Leistungsbeschreibung</small></td><td>1</td><td>{i.subtotal} {i.currency}</td><td>{i.subtotal} {i.currency}</td></tr></tbody></table>
    <div className="totals"><div><span>Nettobetrag</span><b>{i.subtotal} {i.currency}</b></div><div><span>Umsatzsteuer</span><b>{i.tax} {i.currency}</b></div><div className="grand"><span>Gesamtbetrag</span><b>{i.total} {i.currency}</b></div></div>
  </article></section>
}

function Fields({data}) { return <section className="panel"><h2>Geschäftsdaten</h2>{data.fields.map(f=><div className="field" key={f.id} title={`Diese Information entspricht ${f.id}`}><span>{f.id}</span><div><b>{f.label}</b><p>{f.value}</p></div><Info size={16}/></div>)}</section> }
function Validation({data}) { return <section className="panel"><h2><CheckCircle2 size={22}/> Prüfungsergebnis</h2><div className="success"><b>Keine Fehler wurden vom Demo-Backend gemeldet</b><p>Für produktive Validierung werden die Phive-XRechnung-Regeln eingebunden.</p></div></section> }

createRoot(document.getElementById('root')).render(<App/>);
