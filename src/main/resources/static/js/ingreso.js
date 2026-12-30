import { $, alEnviar, api, mostrarError } from './comun.js';

const formulario = $('#formIngreso');
const PANELES = { propietario: '/propietario.html', administrador: '/admin.html' };

mostrarError($('#error'), sessionStorage.getItem('mensajeIngreso'));
sessionStorage.removeItem('mensajeIngreso');

document.querySelectorAll('[data-cedula]').forEach(boton => boton.addEventListener('click', () => {
  const { rol, cedula, password } = boton.dataset;
  formulario.rol.value = rol;
  formulario.cedula.value = cedula;
  formulario.password.value = password;
  formulario.querySelector('button').focus();
}));

alEnviar(formulario, $('#error'), async ({ rol, cedula, password }) => {
  try {
    await api('/acceso/' + rol, { metodo: 'POST', datos: { cedula: cedula.trim(), password } });
  } catch (error) {
    if (error.estado === 409) return location.assign(PANELES[rol]); // ya tenía la sesión abierta
    // Acá un 401 o 403 es un error del formulario, no una sesión vencida.
    return mostrarError($('#error'), error.message);
  }
  if (!matchMedia('(prefers-reduced-motion: reduce)').matches) {
    $('.escena').classList.add('abierta');
    await new Promise(listo => setTimeout(listo, 1000));
  }
  location.assign(PANELES[rol]);
});
