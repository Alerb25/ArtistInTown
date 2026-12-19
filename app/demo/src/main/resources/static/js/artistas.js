// Buscador de /artistas: mientras se escribe pide al servidor el panel de resultados
// (GET /artistas/resultados?nombre=..., HTML ya renderizado) y lo sustituye sin recargar.
// Sin JavaScript el formulario sigue funcionando de forma normal.
(() => {
    const form = document.getElementById('buscador-artistas');
    const panel = document.getElementById('panel-artistas');
    if (!form || !panel) {
        return;
    }
    const input = form.querySelector('input[name="nombre"]');
    const limpiar = document.getElementById('limpiar-busqueda');
    const url = form.dataset.resultadosUrl;
    const RETARDO_MS = 250;

    let temporizador = null;
    let peticion = null;
    let ultimo = input.value.trim();

    async function actualizar() {
        const nombre = input.value.trim();
        if (nombre === ultimo) {
            return;
        }
        ultimo = nombre;

        // cancela la peticion anterior si aun no ha llegado
        if (peticion) {
            peticion.abort();
        }
        peticion = new AbortController();

        limpiar.classList.toggle('d-none', nombre === '');
        // la URL refleja la busqueda: al recargar o volver de un artista se mantiene
        const direccion = new URL(window.location.href);
        if (nombre === '') {
            direccion.searchParams.delete('nombre');
        } else {
            direccion.searchParams.set('nombre', nombre);
        }
        history.replaceState(null, '', direccion);

        try {
            const respuesta = await fetch(`${url}?nombre=${encodeURIComponent(nombre)}`, {
                signal: peticion.signal,
                headers: { 'Accept': 'text/html' },
            });
            if (respuesta.ok) {
                panel.innerHTML = await respuesta.text();
            }
        } catch (e) {
            if (e.name !== 'AbortError') {
                console.error('No se pudo actualizar la búsqueda de artistas', e);
            }
        }
    }

    input.addEventListener('input', () => {
        clearTimeout(temporizador);
        temporizador = setTimeout(actualizar, RETARDO_MS);
    });

    limpiar.addEventListener('click', (e) => {
        e.preventDefault();
        input.value = '';
        input.focus();
        clearTimeout(temporizador);
        actualizar();
    });
})();
