/** Llama a la API. Ante un error lanza una excepción con el mensaje que envió el servidor. */
export async function api(ruta, { metodo = 'GET', datos } = {}) {
  let respuesta;
  try {
    respuesta = await fetch('/api' + ruta, {
      method: metodo,
      headers: datos ? { 'Content-Type': 'application/json' } : {},
      body: datos && JSON.stringify(datos),
    });
  } catch {
    throw new Error('No hay conexión con el servidor. Probá de nuevo en unos segundos.');
  }
  const texto = await respuesta.text();
  let cuerpo = null;
  try { cuerpo = texto && JSON.parse(texto); } catch { /* respuesta sin JSON */ }
  if (!respuesta.ok) {
    const error = new Error(cuerpo?.mensaje ?? 'El servidor no pudo completar la operación.');
    error.estado = respuesta.status;
    throw error;
  }
  return cuerpo;
}

export const $ = selector => document.querySelector(selector);

// ---------- Plantillas: todo valor interpolado se escapa, salvo que ya sea otra plantilla ----------

class Html { constructor(texto) { this.texto = texto; } }

const ENTIDADES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

function aTexto(valor) {
  if (valor instanceof Html) return valor.texto;
  if (Array.isArray(valor)) return valor.map(aTexto).join('');
  if (valor === null || valor === undefined || valor === false) return '';
  return String(valor).replace(/[&<>"']/g, c => ENTIDADES[c]);
}

export const html = (partes, ...valores) => new Html(partes.reduce((t, parte, i) => t + aTexto(valores[i - 1]) + parte));

export function pintar(selector, plantilla) {
  $(selector).innerHTML = aTexto(plantilla);
}

// ---------- Formatos ----------

export const plata = n => '$ ' + Number(n).toLocaleString('es-UY', { maximumFractionDigits: 2 });
export const fechaHora = f => new Date(f).toLocaleString('es-UY', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false }).replace(',', '');
export const fecha = f => new Date(f).toLocaleDateString('es-UY', { day: '2-digit', month: '2-digit', year: 'numeric' });

// ---------- Componentes ----------

export const matricula = m => html`<span class="matricula"><span>${m}</span></span>`;
export const estado = e => html`<span class="estado estado-${e.toLowerCase()}">${e}</span>`;
export const opciones = (lista, primera) => html`${primera && html`<option value="">${primera}</option>`}${lista.map(o => html`<option>${o}</option>`)}`;

/** columnas: [título, función que devuelve la celda, esNúmero] */
export function tabla(filas, columnas, vacio) {
  if (!filas.length) return html`<p class="vacio">${vacio}</p>`;
  const clase = c => c[2] ? 'num' : '';
  return html`<div class="tabla"><table>
    <thead><tr>${columnas.map(c => html`<th class="${clase(c)}">${c[0]}</th>`)}</tr></thead>
    <tbody>${filas.map(f => html`<tr>${columnas.map(c => html`<td class="${clase(c)}">${c[1](f)}</td>`)}</tr>`)}</tbody>
  </table></div>`;
}

export function mostrarError(elemento, mensaje) {
  elemento.textContent = mensaje ?? '';
  elemento.hidden = !mensaje;
}

export function toast(mensaje) {
  document.querySelector('.toast')?.remove();
  const aviso = Object.assign(document.createElement('p'), { className: 'toast', textContent: mensaje });
  aviso.setAttribute('role', 'status');
  document.body.append(aviso);
  setTimeout(() => aviso.remove(), 4000);
}

/** Envía un formulario mostrando el error en su lugar y evitando el doble envío. */
export function alEnviar(formulario, elementoError, accion) {
  formulario.addEventListener('submit', async evento => {
    evento.preventDefault();
    const boton = formulario.querySelector('button:not([type=button])');
    boton.disabled = true;
    mostrarError(elementoError);
    try {
      await accion(Object.fromEntries(new FormData(formulario)));
    } catch (error) {
      if (!volverAlIngreso(error)) mostrarError(elementoError, error.message);
    } finally {
      boton.disabled = false;
    }
  });
}

/** Detalle de los gráficos al pasar el mouse o llegar con el teclado: elementos con data-globo. */
export function activarGlobos() {
  const globo = Object.assign(document.createElement('div'), { className: 'globo', hidden: true });
  document.body.append(globo);
  const mostrar = evento => {
    const marca = evento.target.closest?.('[data-globo]');
    globo.hidden = !marca;
    if (!marca) return;
    globo.textContent = marca.dataset.globo;
    const caja = (marca.querySelector('i') ?? marca).getBoundingClientRect();
    globo.style.left = Math.min(Math.max(caja.left + caja.width / 2, 90), innerWidth - 90) + 'px';
    globo.style.top = caja.top + 'px';
  };
  document.addEventListener('pointerover', mostrar);
  document.addEventListener('focusin', mostrar);
  document.addEventListener('scroll', () => { globo.hidden = true; }, true);
}

// ---------- Sesión y tiempo real ----------

/** Si el error indica que la sesión ya no es válida, vuelve a la pantalla de ingreso. */
export function volverAlIngreso(error) {
  if (error.estado !== 401 && error.estado !== 403) return false;
  sessionStorage.setItem('mensajeIngreso', error.message);
  location.replace('/');
  return true;
}

export function prepararSalida(rol) {
  $('#salir').addEventListener('click', async () => {
    try {
      await api(`/acceso/${rol}/salir`, { metodo: 'POST' });
      location.replace('/');
    } catch (error) {
      toast(error.message);
    }
  });
}

/** Ejecuta la función ahora y cada vez que el servidor avisa un cambio (Server-Sent Events). */
export function enTiempoReal(rol, actualizar) {
  const intentar = () => actualizar().catch(error => volverAlIngreso(error) || toast(error.message));
  const eventos = new EventSource(`/api/${rol}/eventos`);
  let primeraConexion = true;
  eventos.addEventListener('conectado', () => {
    if (!primeraConexion) intentar(); // al reconectar, por si hubo cambios en el medio
    primeraConexion = false;
  });
  eventos.addEventListener('cambio', intentar);
  eventos.addEventListener('error', () => {
    // Si el servidor rechazó la conexión el navegador no reintenta: averiguamos si la sesión terminó.
    if (eventos.readyState === EventSource.CLOSED) intentar();
  });
  return intentar();
}
