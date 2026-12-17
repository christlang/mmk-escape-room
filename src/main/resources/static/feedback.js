// Feedback: Bildschirmfoto der sichtbaren Seite, darauf mit Maus, Finger oder Stift markieren, Text dazu, abschicken.
(() => {
  const base = document.currentScript.src;
  const LIBRARY = new URL('webjars/html2canvas/1.4.1/dist/html2canvas.min.js', base).href;
  const ENDPOINT = new URL('feedback', base).href;
  const PEN = '#e8231b';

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
        <p class="muted">Markiere mit der Maus oder dem Finger, was dir aufgefallen ist.</p>
        <canvas aria-label="Bildschirmfoto zum Markieren"></canvas>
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
  const canvas = dialog.querySelector('canvas');
  const ctx = canvas.getContext('2d');
  const shotArea = dialog.querySelector('.feedback-shot');
  const noShot = dialog.querySelector('.feedback-noshot');
  const include = dialog.querySelector('.feedback-include input');
  const text = dialog.querySelector('textarea');
  const status = dialog.querySelector('.feedback-status');
  const send = dialog.querySelector('button.primary');

  let shot = null;     // Bildschirmfoto als Canvas
  let strokes = [];    // Markierungen: Listen von Punkten in Bildkoordinaten
  let current = null;  // Linie, die gerade gezeichnet wird
  let lineWidth = 4;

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
    const scale = Math.min(window.devicePixelRatio || 1, 2);
    lineWidth = 4 * scale;
    return html2canvas(document.body, {
      x: window.scrollX, y: window.scrollY, width: window.innerWidth, height: window.innerHeight,
      scale, logging: false,
      backgroundColor: getComputedStyle(document.documentElement).backgroundColor,
      ignoreElements: el => el === openButton || el === dialog,
    });
  }

  function redraw() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    if (shot) ctx.drawImage(shot, 0, 0);
    strokes.forEach(drawStroke);
  }

  function drawStroke(points) {
    ctx.strokeStyle = PEN;
    ctx.lineWidth = lineWidth;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.moveTo(...points[0]);
    // Ein einzelner Tipp ergibt einen Punkt
    (points.length > 1 ? points.slice(1) : points).forEach(p => ctx.lineTo(...p));
    ctx.stroke();
  }

  function point(event) {
    const box = canvas.getBoundingClientRect();
    return [(event.clientX - box.left) * canvas.width / box.width, (event.clientY - box.top) * canvas.height / box.height];
  }

  canvas.addEventListener('pointerdown', event => {
    event.preventDefault();
    try { canvas.setPointerCapture(event.pointerId); } catch { /* ohne Capture geht es auch */ }
    current = [point(event)];
    strokes.push(current);
    drawStroke(current);
  });
  canvas.addEventListener('pointermove', event => {
    if (!current) return;
    const last = current[current.length - 1];
    const next = point(event);
    current.push(next);
    drawStroke([last, next]);
  });
  const stop = () => { current = null; };
  canvas.addEventListener('pointerup', stop);
  canvas.addEventListener('pointercancel', stop);

  include.addEventListener('change', () => canvas.classList.toggle('off', !include.checked));

  dialog.addEventListener('click', event => {
    const action = event.target.dataset?.action;
    if (action === 'undo') { strokes.pop(); redraw(); }
    if (action === 'clear') { strokes = []; redraw(); }
    if (action === 'cancel') dialog.close();
  });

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
    if (shot) {
      canvas.width = shot.width;
      canvas.height = shot.height;
      redraw();
    }
    shotArea.hidden = !shot;
    noShot.hidden = !!shot;
    include.checked = true;
    canvas.classList.remove('off');
    status.textContent = '';
    send.disabled = false;
    dialog.showModal();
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
