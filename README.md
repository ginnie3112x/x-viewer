# X-Viewer

Web-App zur Prüfung und Visualisierung von XRechnung-Dateien mit React/Vite, Spring Boot und den passenden phax-Bibliotheken.

## Enthalten

- Phlox liest UBL- und CII-XML in das EN 16931-Modell ein und erstellt eine vollständige HTML-Rechnungsvorschau.
- Die Rechnungs-/Gutschriftansicht ist ein Geschäftsbeleg (nicht nur eine Liste von XML-Feldern).
- BT-/BG-Ansicht kann BT-Nummern in der Phlox-Darstellung einblenden.
- Phive führt die XRechnung 3.0.2-Prüfung aus; Fehlermeldungen, Kennungen und Feldinformationen werden im Prüfungsbereich angezeigt.
- PDF-Export wird serverseitig durch Phlox PDF erzeugt.
- XML wird nicht dauerhaft abgelegt; Uploads sind auf 10 MB begrenzt und DTD/Entity-Deklarationen werden abgewiesen.

## Voraussetzungen

- Java 17+
- Maven 3.8+
- Node.js 20+

## Lokal starten

Terminal 1:

```bash
cd backend
mvn spring-boot:run
```

Terminal 2:

```bash
cd frontend
npm install
npm run dev
```

Öffne http://localhost:5173. Vite leitet `/api` an `http://localhost:8080` weiter.

## API

- `POST /api/invoice/upload` – Multipart-Feld `file`, optionale Query `annotateBtIds=true`; gibt Rechnungsmetadaten, Phlox-HTML, Parserhinweise und Phive-Prüfung als JSON zurück.
- `POST /api/invoice/pdf` – Multipart-Feld `file`; gibt ein serverseitig gerendertes PDF zurück.

## Deployment

Das Backend läuft auf Port `PORT` (Standard 8080). Für den React-Build `npm run build` ausführen und `frontend/dist` statisch hosten. `VITE_API_URL` beim Frontend-Build auf die Backend-Origin setzen. Auf dem Backend `CORS_ALLOWED_ORIGINS` auf exakt die Frontend-Origin setzen.

> Der Validator verwendet derzeit explizit den Phive-Regelsatz `de.xrechnung:*:3.0.2`. EN-16931:2026-Dateien werden nicht fälschlich als mit diesem alten Regelset validiert markiert; die API weist die nicht unterstützte Kombination aus.
