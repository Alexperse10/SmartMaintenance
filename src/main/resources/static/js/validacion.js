/*
 * Validación de formularios en el navegador con expresiones regulares.
 * Cada <input> indica su regex en data-regex y su mensaje en data-error.
 * El servidor vuelve a validar siempre (el usuario podría desactivar JavaScript).
 */
document.querySelectorAll("form[novalidate]").forEach((form) => {
  form.addEventListener("submit", (evento) => {
    let correcto = true;

    form.querySelectorAll("[data-regex]").forEach((campo) => {
      const regex = new RegExp(campo.dataset.regex);
      const error = campo.nextElementSibling;
      const valido = regex.test(campo.value.trim());

      campo.classList.toggle("invalido", !valido);
      if (error && error.classList.contains("error")) {
        error.textContent = valido ? "" : campo.dataset.error;
      }
      if (!valido) correcto = false;
    });

    if (!correcto) evento.preventDefault();
  });
});
