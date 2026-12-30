import { $, activarGlobos, alEnviar, api, enTiempoReal, estado, fecha, fechaHora, html, matricula, opciones, pintar, plata, prepararSalida, tabla, toast, volverAlIngreso } from './comun.js';

const TRANSITOS_POR_PAGINA = 12;
let tablero;
let visibles = TRANSITOS_POR_PAGINA;

async function actualizar() {
  tablero = await api('/propietario/tablero');
  pintarCuenta(tablero);
  pintarVehiculos(tablero.propietario.vehiculos);
  pintarGrafico(tablero.gastoMensual);
  pintarNotificaciones(tablero.notificaciones);
  pintarBonificaciones(tablero.propietario.bonificaciones);
  pintarFiltros();
  pintarTransitos();
  $('#contenido').hidden = false;
}

function pintarCuenta({ propietario: p, totalAhorrado, transitos }) {
  $('#usuario').textContent = $('#nombre').textContent = p.nombre;
  pintar('#estado', html`${estado(p.estado)} <span class="tenue">${p.detalleEstado}</span>`);
  $('#saldo').textContent = plata(p.saldo);
  $('#minimo').textContent = `Te avisamos si baja de ${plata(p.saldoMinimo)}`;
  $('#alertaSaldo').hidden = !p.saldoBajo;
  $('#alertaSaldo').textContent = 'Tu saldo está por debajo del mínimo. Te recomendamos hacer una recarga.';
  const gastado = p.vehiculos.reduce((total, v) => total + v.totalGastado, 0);
  pintar('#indicadores', html`
    <div><dt>Tránsitos</dt><dd>${transitos.length}</dd></div>
    <div><dt>Total gastado</dt><dd>${plata(gastado)}</dd></div>
    <div><dt>Ahorro por bonificaciones</dt><dd>${plata(totalAhorrado)}</dd></div>`);
}

function pintarVehiculos(vehiculos) {
  pintar('#vehiculos', vehiculos.map(v => html`<article class="vehiculo">${matricula(v.matricula)}
    <div><h3>${v.modelo}</h3><p class="tenue">${v.categoria}, ${v.color.toLowerCase()}</p>
    <p>${v.transitos} tránsitos, <strong>${plata(v.totalGastado)}</strong></p></div></article>`));
}

function pintarGrafico(meses) {
  const maximo = Math.max(...meses.map(m => m.total), 1);
  const nombre = (m, formato) => new Date(m.mes + '-01T00:00').toLocaleDateString('es-UY', { month: formato });
  const destacado = meses.findIndex(m => m.total === maximo);
  pintar('#grafico', html`<div class="meses">${meses.map((m, i) => html`
    <div class="mes" tabindex="0" role="img" aria-label="${nombre(m, 'long')}: ${plata(m.total)}, ${m.transitos} tránsitos"
      data-globo="${nombre(m, 'long')}: ${plata(m.total)}\n${m.transitos} tránsitos">
      <div class="mes-area">${(i === destacado || i === meses.length - 1) && html`<b>${plata(m.total)}</b>`}<i style="height:${m.total / maximo * 140}px"></i></div>
      <span>${nombre(m, 'short')}</span></div>`)}</div>`);
}

function pintarNotificaciones(notificaciones) {
  $('#borrar').disabled = !notificaciones.length;
  pintar('#notificaciones', notificaciones.length
    ? notificaciones.map(n => html`<div class="notificacion"><time datetime="${n.fecha}">${fechaHora(n.fecha)}</time>${n.mensaje}</div>`)
    : html`<p class="vacio">No tenés notificaciones. Acá vas a ver tus tránsitos y avisos de saldo.</p>`);
}

function pintarBonificaciones(bonificaciones) {
  pintar('#bonificaciones', tabla(bonificaciones, [
    ['Bonificación', b => html`<strong>${b.bonificacion}</strong>`],
    ['Puesto', b => b.puesto],
    ['Descuento', b => b.descripcion],
    ['Asignada', b => fecha(b.fecha)],
  ], 'No tenés bonificaciones asignadas.'));
}

// ---------- Tránsitos ----------

function pintarFiltros() {
  const conservar = (selector, valores, primera) => {
    const actual = $(selector).value;
    pintar(selector, opciones(valores, primera));
    $(selector).value = valores.includes(actual) ? actual : '';
  };
  conservar('#filtroVehiculo', tablero.propietario.vehiculos.map(v => v.matricula), 'Todos');
  conservar('#filtroPuesto', [...new Set(tablero.transitos.map(t => t.puesto))].sort(), 'Todos');
}

function transitosFiltrados() {
  const vehiculo = $('#filtroVehiculo').value, puesto = $('#filtroPuesto').value;
  return tablero.transitos.filter(t => (!vehiculo || t.matricula === vehiculo) && (!puesto || t.puesto === puesto));
}

function pintarTransitos() {
  const filtrados = transitosFiltrados();
  $('#exportar').disabled = !filtrados.length;
  $('#verMas').hidden = filtrados.length <= visibles;
  $('#verMas').textContent = `Ver más (quedan ${filtrados.length - visibles})`;
  pintar('#transitos', tabla(filtrados.slice(0, visibles), [
    ['Fecha', t => fechaHora(t.fecha)],
    ['Puesto', t => t.puesto],
    ['Vehículo', t => matricula(t.matricula)],
    ['Categoría', t => t.categoria],
    ['Bonificación', t => t.bonificacion ?? '—'],
    ['Tarifa', t => plata(t.tarifa), true],
    ['Descuento', t => t.descuento ? '− ' + plata(t.descuento) : '—', true],
    ['Pagado', t => plata(t.pagado), true],
  ], 'No hay tránsitos para mostrar.'));
}

function exportar() {
  const filas = [['Fecha', 'Puesto', 'Matrícula', 'Categoría', 'Tarifa', 'Bonificación', 'Descuento', 'Pagado'],
    ...transitosFiltrados().map(t => [fechaHora(t.fecha), t.puesto, t.matricula, t.categoria, t.tarifa, t.bonificacion ?? '', t.descuento, t.pagado])];
  const celda = c => `"${String(c).replaceAll('"', '""').replace(/^(\d+)\.(\d+)$/, '$1,$2')}"`;
  const archivo = new Blob(['\ufeff' + filas.map(f => f.map(celda).join(';')).join('\r\n')], { type: 'text/csv' });
  const enlace = Object.assign(document.createElement('a'), { href: URL.createObjectURL(archivo), download: 'transitos.csv' });
  enlace.click();
  URL.revokeObjectURL(enlace.href);
}

// ---------- Acciones ----------

const dialogo = $('#recarga'), formulario = $('#formRecarga');

$('#abrirRecarga').addEventListener('click', () => {
  formulario.reset();
  $('#errorRecarga').hidden = true;
  dialogo.showModal();
  formulario.monto.focus();
});
$('#cancelar').addEventListener('click', () => dialogo.close());
document.querySelectorAll('[data-monto]').forEach(b => b.addEventListener('click', () => { formulario.monto.value = b.dataset.monto; }));
alEnviar(formulario, $('#errorRecarga'), async ({ monto }) => {
  await api('/propietario/recargas', { metodo: 'POST', datos: { monto: monto ? Number(monto) : null } });
  dialogo.close();
  toast(`Recargaste ${plata(monto)}`);
});
$('#borrar').addEventListener('click', async () => {
  try {
    await api('/propietario/notificaciones', { metodo: 'DELETE' });
    toast('Notificaciones borradas');
  } catch (error) {
    volverAlIngreso(error) || toast(error.message);
  }
});
['#filtroVehiculo', '#filtroPuesto'].forEach(filtro => $(filtro).addEventListener('change', () => {
  visibles = TRANSITOS_POR_PAGINA;
  pintarTransitos();
}));
$('#verMas').addEventListener('click', () => {
  visibles += TRANSITOS_POR_PAGINA;
  pintarTransitos();
});
$('#exportar').addEventListener('click', exportar);

activarGlobos();
prepararSalida('propietario');
enTiempoReal('propietario', actualizar);
