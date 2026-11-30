/*
 * Buscador de las tablas: filtra las filas mientras se escribe, sin recargar la página (DOM).
 * Uso: <input class="buscador" data-tabla="idDeLaTabla">
 */
document.querySelectorAll(".buscador").forEach((buscador) => {
  const tabla = document.getElementById(buscador.dataset.tabla);
  if (!tabla) return;

  buscador.addEventListener("input", () => {
    const texto = buscador.value.trim().toLowerCase();
    tabla.querySelectorAll("tbody tr").forEach((fila) => {
      fila.hidden = !fila.textContent.toLowerCase().includes(texto);
    });
  });
});
