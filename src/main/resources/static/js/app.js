/*
 * JavaScript común a todas las páginas:
 *  - Botón hamburguesa: en el móvil abre y cierra el menú; en el ordenador lo pliega.
 *  - localStorage: recuerda si el usuario dejó el menú plegado.
 *  - Formularios con data-confirmar="texto": piden confirmación antes de enviarse.
 */
document.addEventListener("DOMContentLoaded", () => {
  document.querySelectorAll("form[data-confirmar]").forEach((form) => {
    form.addEventListener("submit", (evento) => {
      if (!confirm(form.dataset.confirmar)) {
        evento.preventDefault(); // el usuario ha pulsado "Cancelar": no se envía
      }
    });
  });

  const app = document.querySelector(".app");
  const menu = document.getElementById("menu");
  const boton = document.getElementById("btnMenu");
  if (!app || !menu || !boton) return;

  if (localStorage.getItem("menuPlegado") === "si") {
    app.classList.add("menu-plegado");
  }

  boton.addEventListener("click", () => {
    if (window.matchMedia("(max-width: 768px)").matches) {
      menu.classList.toggle("abierto");
    } else {
      app.classList.toggle("menu-plegado");
      localStorage.setItem("menuPlegado", app.classList.contains("menu-plegado") ? "si" : "no");
    }
  });
});
