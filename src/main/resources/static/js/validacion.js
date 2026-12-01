/*
 * Validación de formularios en el navegador.
 *  - Campos con data-regex: se comprueban con una expresión regular; el mensaje está en data-error.
 *  - Archivos con data-max-mb y data-tipos: se comprueban el tamaño y el tipo antes de enviarlos.
 * El mensaje se escribe en el <small class="error"> que va justo después del campo.
 * El servidor vuelve a validar siempre (el usuario podría desactivar JavaScript).
 */
function mostrarError(campo, mensaje) {
  campo.classList.toggle("invalido", mensaje !== "");
  const error = campo.nextElementSibling;
  if (error && error.classList.contains("error")) {
    error.textContent = mensaje;
  }
  return mensaje === "";
}

function validarRegex(campo) {
  const regex = new RegExp(campo.dataset.regex);
  return mostrarError(campo, regex.test(campo.value.trim()) ? "" : campo.dataset.error);
}

function validarArchivo(campo) {
  const archivo = campo.files[0];
  let mensaje = "";
  if (archivo) {
    const tipos = campo.dataset.tipos.split(",");
    const maxBytes = Number(campo.dataset.maxMb) * 1024 * 1024;
    if (!tipos.includes(archivo.type)) {
      mensaje = "El archivo debe ser JPG o PNG";
    } else if (archivo.size > maxBytes) {
      mensaje = `La foto pesa ${(archivo.size / 1024 / 1024).toFixed(1)} MB y el máximo es ${campo.dataset.maxMb} MB`;
    }
  }
  return mostrarError(campo, mensaje);
}

document.querySelectorAll("form[novalidate]").forEach((form) => {
  const camposRegex = form.querySelectorAll("[data-regex]");
  const archivos = form.querySelectorAll("input[type='file'][data-max-mb]");

  // El error de la foto se muestra en cuanto se elige, sin esperar a enviar
  archivos.forEach((campo) => campo.addEventListener("change", () => validarArchivo(campo)));

  form.addEventListener("submit", (evento) => {
    let correcto = true;
    camposRegex.forEach((campo) => { if (!validarRegex(campo)) correcto = false; });
    archivos.forEach((campo) => { if (!validarArchivo(campo)) correcto = false; });
    if (!correcto) evento.preventDefault();
  });
});
