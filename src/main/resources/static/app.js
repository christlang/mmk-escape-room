// Aufgabe 6: Dreien hervorheben
document.querySelector('[data-toggle=digits]')?.addEventListener('click', event => {
  const on = document.getElementById('digits').classList.toggle('lit');
  event.target.setAttribute('aria-pressed', on);
  event.target.textContent = on ? 'Rudolfs Nase ausschalten' : 'Rudolfs Nase einschalten';
});

// Aufgabe 21: unbeschriftete Knöpfe
document.querySelectorAll('.panel button').forEach(button => button.addEventListener('click', () => {
  document.getElementById('panel-out').textContent = button.dataset.message;
}));

// Aufgabe 23: Kontrastverhältnis nach WCAG gegen Weiß
const slider = document.getElementById('contrast');
if (slider) {
  const update = () => {
    const grey = 255 - slider.value;
    const c = grey / 255;
    const luminance = c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
    const ratio = Math.floor(1.05 / (luminance + 0.05) * 10) / 10;
    document.getElementById('contrast-text').style.color = `rgb(${grey},${grey},${grey})`;
    document.getElementById('contrast-out').textContent = `${ratio.toLocaleString('de-DE')} : 1`;
  };
  slider.addEventListener('input', update);
  update();
}

// Aufgabe 29: Chat mit dem Santa-Bot
const botForm = document.getElementById('bot-form');
botForm?.addEventListener('submit', async event => {
  event.preventDefault();
  const input = document.getElementById('bot-input');
  const chat = document.getElementById('chat');
  const say = (text, css) => {
    const p = document.createElement('p');
    p.className = css;
    p.textContent = text;
    chat.append(p);
    chat.scrollTop = chat.scrollHeight;
  };
  const body = new URLSearchParams({ message: input.value });
  say(input.value, 'my-msg');
  input.value = '';
  try {
    const response = await fetch(botForm.action, { method: 'POST', body });
    if (!response.ok) throw new Error(response.status);
    say(await response.text(), 'bot-msg');
  } catch {
    say('Verbindung zum Nordpol unterbrochen. Versuch es noch einmal.', 'bot-msg');
  }
});

// Rangliste alle 5 Sekunden aktualisieren
const ranking = document.getElementById('ranking');
if (ranking) {
  setInterval(async () => {
    try {
      const response = await fetch(ranking.dataset.url);
      if (response.ok) ranking.innerHTML = await response.text();
    } catch { /* beim nächsten Mal wieder versuchen */ }
  }, 5000);
}
