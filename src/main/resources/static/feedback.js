// Feedback: Bildschirmfoto der sichtbaren Seite, darauf mit Maus, Finger oder Stift markieren, Text dazu, abschicken.
// Seiten mit <body data-feedback="aus"> bekommen keinen Knopf, z. B. die Rangliste auf dem Beamer.
(() => {
  if (document.body.dataset.feedback === 'aus') return;

  const base = document.currentScript.src;
  const LIBRARY = new URL('webjars/html2canvas/1.4.1/dist/html2canvas.min.js', base).href;
  const ENDPOINT = new URL('feedback', base).href;
  const PEN = '#e8231b';
  const PEN_WIDTH = 3;  // Bildschirmpixel, unabhängig vom Zoom
  const MAX_ZOOM = 6;

  const openButton = document.createElement('button');
  openButton.type = 'button';
  openButton.className = 'feedback-open';
  openButton.textContent = '💬 Feedback';
  document.body.append(openButton);

  const dialog = document.createElement('dialog');
  dialog.className = 'feedback';
  dialog.setAttribute('aria-labelledby', 'feedback-title');
  dialog.innerHTML = `
    <form class="card">
      <h2 id="feedback-title">Feedback geben</h2>
      <div class="feedback-shot">
        <p class="muted">Markiere mit der Maus oder dem Finger, was dir aufgefallen ist.
          Zoomen: zwei Finger, Mausrad oder + und −.</p>
        <div class="feedback-zoom" role="toolbar" aria-label="Ansicht">
          <button type="button" data-action="zoom-out" aria-label="Verkleinern">−</button>
          <output aria-live="polite">100 %</output>
          <button type="button" data-action="zoom-in" aria-label="Vergrößern">+</button>
          <button type="button" data-action="fit">Einpassen</button>
          <button type="button" data-action="pan" aria-pressed="false">✋ Verschieben</button>
        </div>
        <div class="feedback-view">
          <canvas aria-label="Bildschirmfoto zum Markieren"></canvas>
        </div>
        <div class="feedback-tools">
          <button type="button" data-action="undo">Rückgängig</button>
          <button type="button" data-action="clear">Alles löschen</button>
          <label class="feedback-include"><input type="checkbox" checked> Bildschirmfoto mitschicken</label>
        </div>
      </div>
      <p class="feedback-noshot muted" hidden>Ein Bildschirmfoto war hier leider nicht möglich. Du kannst trotzdem schreiben.</p>
      <label for="feedback-text">Was möchtest du uns sagen?</label>
      <textarea id="feedback-text" rows="3" maxlength="2000" required></textarea>
      <p class="feedback-status" role="status"></p>
      <div class="feedback-actions">
        <button type="button" data-action="cancel">Abbrechen</button>
        <button class="primary">Senden</button>
      </div>
    </form>`;
  document.body.append(dialog);

  const form = dialog.querySelector('form');
  const view = dialog.querySelector('.feedback-view');
  const canvas = dialog.querySelector('canvas');
  const ctx = canvas.getContext('2d');
  const zoomLabel = dialog.querySelector('.feedback-zoom output');
  const panButton = dialog.querySelector('[data-action=pan]');
  const shotArea = dialog.querySelector('.feedback-shot');
  const noShot = dialog.querySelector('.feedback-noshot');
  const include = dialog.querySelector('.feedback-include input');
  const text = dialog.querySelector('textarea');
  const status = dialog.querySelector('.feedback-status');
  const send = dialog.querySelector('button.primary');

  let shot = null;     // Bildschirmfoto als Canvas
  let strokes = [];    // Markierungen: {width, points} in Bildpixeln
  let current = null;  // Linie, die gerade gezeichnet wird

  // Ansicht: Das Canvas wird auf die Größe fit eingepasst, dann um zoom vergrößert und um (x, y) verschoben.
  let fit = 1, zoom = 1, x = 0, y = 0;
  let panMode = false;
  const pointers = new Map();  // aktive Finger, Stifte, Maus: id -> {x, y}
  let gesture = null;          // laufendes Verschieben oder Zoomen

  // ---------- Bildschirmfoto ----------

  function loadLibrary() {
    if (window.html2canvas) return Promise.resolve(window.html2canvas);
    return new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = LIBRARY;
      script.onload = () => resolve(window.html2canvas);
      script.onerror = reject;
      document.head.append(script);
    });
  }

  async function takeScreenshot() {
    const html2canvas = await loadLibrary();
    return html2canvas(document.body, {
      x: window.scrollX, y: window.scrollY, width: window.innerWidth, height: window.innerHeight,
      scale: Math.min(window.devicePixelRatio || 1, 2), logging: false,
      backgroundColor: getComputedStyle(document.documentElement).backgroundColor,
      ignoreElements: el => el === openButton || el === dialog,
    });
  }

  // ---------- Zeichnen ----------

  function redraw() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    if (shot) ctx.drawImage(shot, 0, 0);
    strokes.forEach(s => drawStroke(s, s.points));
  }

  function drawStroke(stroke, points) {
    ctx.strokeStyle = PEN;
    ctx.lineWidth = stroke.width;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(...points[0]);
    // Ein einzelner Tipp ergibt einen Punkt
    (points.length > 1 ? points.slice(1) : points).forEach(p => ctx.lineTo(...p));
    ctx.stroke();
  }

  /** Bildpixel unter dem Zeiger. getBoundingClientRect berücksichtigt Zoom und Verschiebung. */
  function imagePoint(event) {
    const box = canvas.getBoundingClientRect();
    return [(event.clientX - box.left) * canvas.width / box.width, (event.clientY - box.top) * canvas.height / box.height];
  }

  // ---------- Ansicht ----------

  /** Passt das Bild ohne Zoom in den Dialog ein. */
  function layout() {
    if (!shot) return;
    fit = Math.min(shotArea.clientWidth / canvas.width, window.innerHeight * 0.45 / canvas.height);
    const width = canvas.width * fit, height = canvas.height * fit;
    canvas.style.width = view.style.width = `${width}px`;
    canvas.style.height = view.style.height = `${height}px`;
    apply();
  }

  /** Verschiebung so begrenzen, dass kein leerer Rand entsteht, und anwenden. */
  function apply() {
    const width = canvas.width * fit, height = canvas.height * fit;
    x = Math.min(0, Math.max(width - width * zoom, x));
    y = Math.min(0, Math.max(height - height * zoom, y));
    canvas.style.transform = `translate(${x}px, ${y}px) scale(${zoom})`;
    zoomLabel.textContent = `${Math.round(zoom * 100)} %`;
    view.classList.toggle('panning', panMode);
  }

  /** Zoomt so, dass der Punkt (px, py) der Ansicht an seiner Stelle bleibt. */
  function zoomAt(newZoom, px, py) {
    newZoom = Math.min(MAX_ZOOM, Math.max(1, newZoom));
    x = px - (px - x) * newZoom / zoom;
    y = py - (py - y) * newZoom / zoom;
    zoom = newZoom;
    apply();
  }

  function zoomCenter(factor) {
    zoomAt(zoom * factor, view.clientWidth / 2, view.clientHeight / 2);
  }

  function viewPoint(p) {
    const box = view.getBoundingClientRect();
    return [p.x - box.left, p.y - box.top];
  }

  /** Mitte und Abstand der aktiven Zeiger; bei einem Zeiger nur seine Position. */
  function pinch() {
    const [a, b] = [...pointers.values()];
    return b ? { mid: { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 }, distance: Math.hypot(a.x - b.x, a.y - b.y) }
             : { mid: a, distance: 0 };
  }

  function startGesture() {
    gesture = { ...pinch(), zoom, x, y };
  }

  function moveGesture() {
    const now = pinch();
    // erst mitziehen, dann um die aktuelle Mitte zoomen
    x = gesture.x + now.mid.x - gesture.mid.x;
    y = gesture.y + now.mid.y - gesture.mid.y;
    zoom = gesture.zoom;
    if (now.distance > 0 && gesture.distance > 0) {
      zoomAt(gesture.zoom * now.distance / gesture.distance, ...viewPoint(now.mid));
    } else {
      apply();
    }
  }

  // ---------- Zeiger: ein Finger zeichnet, zwei Finger zoomen und verschieben ----------

  view.addEventListener('pointerdown', event => {
    event.preventDefault();
    try { view.setPointerCapture(event.pointerId); } catch { /* ohne Capture geht es auch */ }
    pointers.set(event.pointerId, { x: event.clientX, y: event.clientY });
    const middleMouse = event.pointerType === 'mouse' && event.button === 1;
    if (pointers.size >= 2) {
      // Der zweite Finger macht aus der angefangenen Linie eine Geste
      if (current) { strokes.pop(); current = null; redraw(); }
      startGesture();
    } else if (panMode || middleMouse) {
      startGesture();
    } else if (event.button === 0) {
      const width = PEN_WIDTH * canvas.width / canvas.getBoundingClientRect().width;
      current = { width, points: [imagePoint(event)] };
      strokes.push(current);
      drawStroke(current, current.points);
    }
  });

  view.addEventListener('pointermove', event => {
    if (!pointers.has(event.pointerId)) return;
    pointers.set(event.pointerId, { x: event.clientX, y: event.clientY });
    if (gesture) {
      moveGesture();
    } else if (current) {
      const last = current.points[current.points.length - 1];
      const next = imagePoint(event);
      current.points.push(next);
      drawStroke(current, [last, next]);
    }
  });

  const stop = event => {
    pointers.delete(event.pointerId);
    current = null;
    // Von zwei Fingern auf einen: weiter verschieben, nicht plötzlich zeichnen
    if (gesture && pointers.size > 0) startGesture(); else gesture = null;
  };
  view.addEventListener('pointerup', stop);
  view.addEventListener('pointercancel', stop);

  view.addEventListener('wheel', event => {
    event.preventDefault();
    zoomAt(zoom * Math.exp(-event.deltaY * 0.0015), ...viewPoint({ x: event.clientX, y: event.clientY }));
  }, { passive: false });

  window.addEventListener('resize', () => { if (dialog.open) layout(); });

  include.addEventListener('change', () => shotArea.classList.toggle('off', !include.checked));

  dialog.addEventListener('click', event => {
    const action = event.target.closest('[data-action]')?.dataset.action;
    if (action === 'undo') { strokes.pop(); redraw(); }
    if (action === 'clear') { strokes = []; redraw(); }
    if (action === 'zoom-in') zoomCenter(1.5);
    if (action === 'zoom-out') zoomCenter(1 / 1.5);
    if (action === 'fit') { zoom = 1; x = 0; y = 0; apply(); }
    if (action === 'pan') { panMode = !panMode; panButton.setAttribute('aria-pressed', panMode); apply(); }
    if (action === 'cancel') dialog.close();
  });

  // ---------- Öffnen und Senden ----------

  openButton.addEventListener('click', async () => {
    openButton.disabled = true;
    openButton.textContent = '📸 Einen Moment …';
    try {
      shot = await takeScreenshot();
    } catch {
      shot = null;
    }
    openButton.disabled = false;
    openButton.textContent = '💬 Feedback';

    strokes = [];
    zoom = 1; x = 0; y = 0; panMode = false;
    panButton.setAttribute('aria-pressed', 'false');
    shotArea.hidden = !shot;
    noShot.hidden = !!shot;
    include.checked = true;
    shotArea.classList.remove('off');
    status.textContent = '';
    send.disabled = false;
    dialog.showModal();
    if (shot) {
      canvas.width = shot.width;
      canvas.height = shot.height;
      redraw();
      layout();  // erst nach showModal: vorher hat der Dialog keine Breite
    }
    text.focus();
  });

  form.addEventListener('submit', async event => {
    event.preventDefault();
    send.disabled = true;
    status.textContent = 'Wird gesendet …';
    const data = new FormData();
    data.append('text', text.value);
    data.append('page', location.pathname + location.search);
    if (shot && include.checked) {
      // Immer das ganze Bild in voller Auflösung, egal wie weit gerade gezoomt ist
      const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.85));
      if (blob) data.append('screenshot', blob, 'bildschirmfoto.jpg');
    }
    try {
      const response = await fetch(ENDPOINT, { method: 'POST', body: data });
      const plain = response.headers.get('content-type')?.startsWith('text/plain');
      if (response.ok) {
        status.textContent = await response.text();
        text.value = '';
        setTimeout(() => dialog.close(), 1500);
        return;
      }
      status.textContent = plain ? await response.text()
        : response.status === 413 ? 'Das Bildschirmfoto ist zu groß.' : 'Senden hat nicht geklappt. Versuch es noch einmal.';
    } catch {
      status.textContent = 'Keine Verbindung. Versuch es noch einmal.';
    }
    send.disabled = false;
  });
})();
