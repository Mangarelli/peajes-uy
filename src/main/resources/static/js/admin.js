import { $, activarGlobos, alEnviar, api, enTiempoReal, estado, fecha, fechaHora, html, matricula, mostrarError, opciones, pintar, plata, prepararSalida, tabla, toast, volverAlIngreso } from './comun.js';

let catalogo;
let propietarios = [];
let fichaActual = null; // propietario que está en pantalla

// ---------- Navegación: la sección y el propietario elegido viven en la URL, así sobreviven a una recarga ----------

const VISTAS = { resumen: actualizarResumen, transito: async () => {}, propietarios: actualizarPropietarios, puestos: async () => {} };

function ruta() {
  const [vista, cedula] = location.hash.slice(1).split('/');
  return { vista: vista in VISTAS ? vista : 'resumen', cedula: cedula && decodeURIComponent(cedula) };
}

async function actualizar() {
  if (!catalogo) {
    catalogo = await api('/admin/catalogo');
    prepararFormularios();
  }
  const { vista } = ruta();
  await VISTAS[vista]();
  document.querySelectorAll('[data-vista]').forEach(v => { v.hidden = v.dataset.vista !== vista; });
  document.querySelectorAll('.barra nav a').forEach(a => a.hash === '#' + vista ? a.setAttribute('aria-current', 'page') : a.removeAttribute('aria-current'));
  $('#contenido').hidden = false;
}

const actualizarConErrores = () => actualizar().catch(e => volverAlIngreso(e) || toast(e.message));

// ---------- Resumen ----------

async function actualizarResumen() {
  const r = await api('/admin/resumen?dias=' + $('#periodo input:checked').value);
  pintar('#indicadores', html`
    <div><dt>Recaudación</dt><dd>${plata(r.recaudacion)}</dd></div>
    <div><dt>Tránsitos</dt><dd>${r.transitos}</dd></div>
    <div><dt>Descuentos otorgados</dt><dd>${plata(r.bonificado)}</dd></div>
    <div><dt>Cuentas con saldo bajo</dt><dd>${r.saldosBajos}</dd></div>`);
  const maximo = Math.max(...r.porPuesto.map(p => p.recaudacion), 1);
  pintar('#porPuesto', r.porPuesto.map(p => html`
    <div class="barra-h" tabindex="0" role="img" aria-label="${p.puesto}: ${plata(p.recaudacion)}, ${p.transitos} tránsitos" data-globo="${p.puesto}: ${plata(p.recaudacion)}\n${p.transitos} tránsitos">
      <span>${p.puesto}</span><div><i style="width:${p.recaudacion / maximo * 100}%"></i><b>${plata(p.recaudacion)}</b></div></div>`));
  pintar('#porEstado', tabla(r.porEstado, [['Estado', e => estado(e.estado)], ['Propietarios', e => e.propietarios, true]], ''));
  pintar('#ultimos', tabla(r.ultimos, [
    ['Fecha', t => fechaHora(t.fecha)],
    ['Puesto', t => t.puesto],
    ['Vehículo', t => matricula(t.matricula)],
    ['Propietario', t => t.propietario],
    ['Bonificación', t => t.bonificacion ?? '—'],
    ['Pagado', t => plata(t.pagado), true],
  ], 'No hubo tránsitos en este período.'));
}

// ---------- Emular tránsito ----------

const formTransito = $('#formTransito');

function pintarTarifas() {
  const puesto = catalogo.puestos.find(p => p.nombre === formTransito.puesto.value);
  pintar('#tarifas', puesto ? tabla(puesto.tarifas, [['Categoría', t => t.categoria], ['Tarifa', t => plata(t.monto), true]], '') : '');
}

function pintarTicket(resultado) {
  if (!resultado) {
    return pintar('#ticket', html`<p class="vacio panel">Cuando registres un tránsito, acá vas a ver el comprobante con lo que se cobró.</p>`);
  }
  const { transito: t, propietario: p } = resultado;
  pintar('#ticket', html`<article class="ticket">
    <header><div><h2>Peaje ${t.puesto}</h2><p class="tenue">${fechaHora(t.fecha)}</p></div>${matricula(t.matricula)}</header>
    <div><strong>${p.nombre}</strong><p>${estado(p.estado)}</p></div>
    <dl><dt>Tarifa (${t.categoria})</dt><dd>${plata(t.tarifa)}</dd>
      <dt>Bonificación${t.bonificacion && ` ${t.bonificacion}`}</dt><dd>${t.descuento ? '− ' + plata(t.descuento) : 'No aplica'}</dd>
      <dt class="total">Pagado</dt><dd class="total">${plata(t.pagado)}</dd></dl>
    <p>Saldo después del tránsito: <strong>${plata(p.saldo)}</strong></p></article>`);
}

function ahoraLocal() {
  const ahora = new Date();
  return new Date(ahora - ahora.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

alEnviar(formTransito, $('#errorTransito'), async ({ puesto, matricula, fecha }) => {
  const resultado = await api('/admin/transitos', { metodo: 'POST', datos: { puesto, matricula, fecha: fecha || null } });
  sessionStorage.setItem('ultimoTransito', JSON.stringify(resultado));
  pintarTicket(resultado);
  toast('Tránsito registrado');
});

// ---------- Propietarios ----------

const formBuscar = $('#formBuscar'), formEstado = $('#formEstado'), formBonificacion = $('#formBonificacion');
const errorDe = formulario => formulario.querySelector('.aviso-error');
const sinTildes = texto => texto.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '');

function coincidencias() {
  const buscado = sinTildes(formBuscar.texto.value.trim());
  return propietarios.filter(p => p.cedula.includes(buscado) || sinTildes(p.nombre).includes(buscado));
}

async function actualizarPropietarios() {
  propietarios = await api('/admin/propietarios');
  pintarLista();
  const { cedula } = ruta();
  pintarFicha(propietarios.find(p => p.cedula === cedula));
  if (cedula && !fichaActual) mostrarError($('#errorBuscar'), 'No existe el propietario');
}

function pintarLista() {
  const { cedula } = ruta();
  const lista = coincidencias();
  pintar('#lista', lista.length ? lista.map(p => html`<li><a href="#propietarios/${p.cedula}" ${p.cedula === cedula && html`aria-current="true"`}>
    <strong>${p.nombre}</strong><span class="num ${p.saldoBajo && 'bajo'}">${plata(p.saldo)}</span>
    <span class="tenue">${p.cedula}</span>${estado(p.estado)}</a></li>`) : html`<li class="vacio">Ningún propietario coincide con la búsqueda.</li>`);
}

function pintarFicha(p) {
  const anterior = fichaActual;
  fichaActual = p ?? null;
  $('#ficha').hidden = !p;
  $('#sinSeleccion').hidden = !!p;
  if (!p) return;
  pintar('#datos', html`<div class="ficha-titulo"><div><h2>${p.nombre}</h2><p class="tenue">Cédula ${p.cedula}</p></div>${estado(p.estado)}</div>
    <dl class="indicadores"><div><dt>Saldo</dt><dd class="${p.saldoBajo && 'bajo'}">${plata(p.saldo)}</dd></div>
      <div><dt>Mínimo para alerta</dt><dd>${plata(p.saldoMinimo)}</dd></div>
      <div><dt>Tránsitos</dt><dd>${p.vehiculos.reduce((n, v) => n + v.transitos, 0)}</dd></div></dl>
    <div class="matriculas">${p.vehiculos.map(v => matricula(v.matricula))}</div>`);
  pintar('#asignadas', tabla(p.bonificaciones, [
    ['Bonificación', b => html`<strong>${b.bonificacion}</strong>`],
    ['Puesto', b => b.puesto],
    ['Asignada', b => fecha(b.fecha)],
    ['', b => html`<button type="button" class="boton boton-suave" data-quitar="${b.puesto}" aria-label="Quitar bonificación en ${b.puesto}">Quitar</button>`, true],
  ], 'No tiene bonificaciones asignadas.'));
  // Una actualización en vivo no debe pisar lo que el administrador está eligiendo.
  const cambioDePersona = anterior?.cedula !== p.cedula;
  if (cambioDePersona || anterior.estado !== p.estado) {
    formEstado.estado.value = p.estado;
    explicarEstado();
  }
  if (cambioDePersona) {
    formBonificacion.reset();
    [formEstado, formBonificacion].forEach(f => mostrarError(errorDe(f)));
    mostrarError($('#errorBuscar'));
  }
}

function explicarEstado() {
  $('#ayudaEstado').textContent = catalogo.estados.find(e => e.nombre === formEstado.estado.value)?.descripcion ?? '';
}

formBuscar.texto.addEventListener('input', () => { mostrarError($('#errorBuscar')); pintarLista(); });
formBuscar.addEventListener('submit', evento => {
  evento.preventDefault();
  const lista = coincidencias();
  if (!formBuscar.texto.value.trim()) return mostrarError($('#errorBuscar'), 'Ingresá una cédula o un nombre');
  if (!lista.length) return mostrarError($('#errorBuscar'), 'No existe el propietario');
  if (lista.length === 1) location.hash = 'propietarios/' + lista[0].cedula;
});

formEstado.estado.addEventListener('change', explicarEstado);
alEnviar(formEstado, errorDe(formEstado), async datos => {
  const p = await api(`/admin/propietarios/${fichaActual.cedula}/estado`, { metodo: 'PUT', datos });
  toast(`${p.nombre} ahora está en estado ${p.estado}`);
});
alEnviar(formBonificacion, errorDe(formBonificacion), async datos => {
  await api(`/admin/propietarios/${fichaActual.cedula}/bonificaciones`, { metodo: 'POST', datos });
  formBonificacion.reset();
  toast('Bonificación asignada');
});
$('#asignadas').addEventListener('click', async evento => {
  const puesto = evento.target.dataset.quitar;
  if (!puesto) return;
  try {
    await api(`/admin/propietarios/${fichaActual.cedula}/bonificaciones?puesto=${encodeURIComponent(puesto)}`, { metodo: 'DELETE' });
    toast('Bonificación quitada');
  } catch (error) {
    volverAlIngreso(error) || mostrarError(errorDe(formBonificacion), error.message);
  }
});

// ---------- Inicio ----------

function prepararFormularios() {
  const puestos = catalogo.puestos.map(p => p.nombre);
  $('#usuario').textContent = catalogo.administrador;
  pintar('#formTransito select', opciones(puestos, 'Elegí un puesto'));
  pintar('#formBonificacion [name=puesto]', opciones(puestos, 'Elegí un puesto'));
  pintar('#formBonificacion [name=bonificacion]', opciones(catalogo.bonificaciones.map(b => b.nombre), 'Elegí una bonificación'));
  pintar('#formEstado select', opciones(catalogo.estados.map(e => e.nombre)));
  pintar('#matriculas', catalogo.vehiculos.map(v => html`<option value="${v.matricula}">${v.modelo} (${v.categoria}), ${v.propietario}</option>`));
  pintar('#puestos', catalogo.puestos.map(p => html`<article class="puesto"><h2>${p.nombre}</h2><p>${p.direccion}</p>
    <table><tbody>${p.tarifas.map(t => html`<tr><td>${t.categoria}</td><td class="num">${plata(t.monto)}</td></tr>`)}</tbody></table></article>`));
  formTransito.fecha.value = ahoraLocal();
  formTransito.puesto.addEventListener('change', pintarTarifas);
  pintarTicket(JSON.parse(sessionStorage.getItem('ultimoTransito')));
}

addEventListener('hashchange', actualizarConErrores);
$('#periodo').addEventListener('change', actualizarConErrores);
activarGlobos();
prepararSalida('administrador');
enTiempoReal('admin', actualizar);
