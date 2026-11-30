'use strict';

const avisoExito = u('[data-aviso-exito]');
if (avisoExito.length) {
    setTimeout(() => avisoExito.remove(), 5000);
}

// Bootstrap abre la advertencia; PHP procesa la baja al confirmar el formulario.
const deleteModal = u('#eliminar-modelo-modal');
const deleteId = u('#eliminar-modelo-id').first();
const confirmDelete = u('#confirmar-eliminacion').first();
// Copiar ID y nombre del boton al modal. Esto prepara la confirmacion, no elimina.
deleteModal.on('show.bs.modal', (event) => {
    const button = event.relatedTarget;
    deleteId.value = button?.dataset.id || '';
    confirmDelete.disabled = !/^[1-9]\d*$/.test(deleteId.value);
    u('#eliminar-modelo-mensaje').text(`¿Quieres eliminar el modelo ${button?.dataset.nombre || ''}?`);
});
// Dejar el foco en Cancelar para que confirmar sea una decision explicita.
deleteModal.on('shown.bs.modal', () => {
    u('#cancelar-eliminacion').first().focus();
});
// Limpiar el ID al cerrar para no reutilizar accidentalmente el registro anterior.
deleteModal.on('hidden.bs.modal', () => {
    deleteId.value = '';
    confirmDelete.disabled = true;
});
// Comprobar el ID antes del envio nativo POST y evitar repetir clics al confirmar.
u('#eliminar-modelo-form').on('submit', (event) => {
    if (!/^[1-9]\d*$/.test(deleteId.value)) event.preventDefault();
    else confirmDelete.disabled = true;
});

const fields = [
    ['Nombre_Modelo', 'Nombre del modelo', 'text'],
    ['Fabricante', 'Fabricante', 'text'],
    ['Año_Modelo', 'Año del modelo', 'select'],
    ['Color_Base', 'Color base', 'text'],
    ['Pais_Fabricacion', 'País de fabricación', 'text'],
    ['Numero_Cilindros', 'Número de cilindros', 'select'],
    ['Numero_Puertas', 'Número de puertas', 'select'],
    ['Capacidad_Pasajeros', 'Capacidad de pasajeros', 'select'],
    ['Peso_KG', 'Peso (kg)', 'range'],
    ['ID_Modelo', 'ID', 'range']
];
// Opciones fijas: no dependen de los registros existentes.
const predefinedOptions = {
    'Año_Modelo': [
        ['1:1979', 'Antes de 1980'],
        ...Array.from({length: 48}, (_, index) => {
            const year = 2027 - index;
            return [String(year), String(year)];
        }),
        ['2028:32767', '2028 en adelante']
    ],
    Numero_Cilindros: Array.from({length: 17}, (_, value) => [String(value), value === 0 ? '0 (motor electrico)' : String(value)]).concat([['17:127', '17 o mas']]),
    Numero_Puertas: [1, 2, 3, 4, 5, 6].map(value => [String(value), String(value)]).concat([['7:127', '7 o más']]),
    Capacidad_Pasajeros: Array.from({length: 9}, (_, index) => [String(index + 1), String(index + 1)]).concat([['10:127', '10 o más']]),
    Peso_KG: [['0:999.99', 'Menos de 1,000 kg'], ['1000:1499.99', '1,000 a menos de 1,500 kg'], ['1500:1999.99', '1,500 a menos de 2,000 kg'], ['2000:2999.99', '2,000 a menos de 3,000 kg'], ['3000:99999.99', '3,000 kg o más']],
    ID_Modelo: [['1:100', '1 a 100'], ['101:500', '101 a 500'], ['501:1000', '501 a 1,000'], ['1001:2147483647', 'Más de 1,000']]
};

const entries = iniciarFiltroCatalogo({
    fields,
    predefinedOptions,
    rowsId: 'model-rows',
    dataKey: 'modelo',
    emptyId: 'empty-models',
    plural: 'modelos',
    emptyMessage: 'No hay modelos registrados.'
});
const detailsDialog = u('#details-dialog').first();

// Los detalles se muestran con textContent, sin interpretar los valores como HTML.
entries.forEach(({element, data: row}) => {
    u(element).find('[data-detalles]').on('click', () => {
        const list = u('#model-details').empty();
        [fields[9], ...fields.slice(0, 9)].forEach(([key, label]) => {
            const dt = u('<dt>').text(label);
            const dd = u('<dd>').text(key === 'Peso_KG' ? `${Number(row[key]).toFixed(2)} kg` : row[key]);
            list.append([dt.first(), dd.first()]);
        });
        detailsDialog.showModal();
    });
});

// Request filtered model rows from the API and apply the result to the table.
const filtroCampoModelo = document.getElementById('buscar-por');
const filtroValorModelo = document.getElementById('filter-container');
const estadoResultadosModelo = document.getElementById('results');
const filaSinModelos = document.getElementById('empty-models');
const criteriosFiltroModelo = new Map([
    ['todos', 'todos'],
    [fields[0][0], 'nombre_modelo'],
    [fields[1][0], 'fabricante'],
    [fields[2][0], 'anio'],
    [fields[3][0], 'color'],
    [fields[4][0], 'pais'],
    [fields[5][0], 'cilindros'],
    [fields[6][0], 'puertas'],
    [fields[7][0], 'pasajeros'],
    [fields[8][0], 'peso'],
    [fields[9][0], 'id']
]);
let solicitudFiltroActual = 0;
let temporizadorFiltroTexto;

async function consultarFiltroModelo(criterio, valor) {
    const solicitud = ++solicitudFiltroActual;
    estadoResultadosModelo.textContent = 'Consultando modelos...';

    try {
        const parametros = new URLSearchParams({criterio, valor});
        const respuesta = await fetch(`../../backend/controllers/modelos_api.php?${parametros}`);
        const resultado = await respuesta.json();

        if (!respuesta.ok) {
            throw new Error(resultado.mensaje || 'No se pudieron consultar los modelos.');
        }
        if (!Array.isArray(resultado.datos)) {
            throw new Error('La respuesta del servidor no tiene el formato esperado.');
        }
        if (solicitud !== solicitudFiltroActual) return;

        const idsEncontrados = new Set(resultado.datos.map(modelo => String(modelo.ID_Modelo)));
        let visibles = 0;
        entries.forEach(({element, data}) => {
            element.hidden = !idsEncontrados.has(String(data.ID_Modelo));
            if (!element.hidden) visibles++;
        });

        filaSinModelos.hidden = visibles > 0;
        filaSinModelos.firstElementChild.textContent = entries.length
            ? 'No hay coincidencias.'
            : 'No hay modelos registrados.';
        estadoResultadosModelo.textContent = `${visibles} de ${entries.length} modelos`;
    } catch (error) {
        if (solicitud === solicitudFiltroActual) {
            estadoResultadosModelo.textContent = error.message;
        }
    }
}

// Text searches wait briefly so typing sends one request after the pause.
filtroValorModelo.addEventListener('input', event => {
    ++solicitudFiltroActual;
    clearTimeout(temporizadorFiltroTexto);

    const campo = filtroCampoModelo.value;
    const modo = campo === 'todos' ? 'text' : fields.find(([key]) => key === campo)?.[2];
    if (modo !== 'text') return;

    const valor = event.target.value.trim();
    if (!valor) return;
    temporizadorFiltroTexto = setTimeout(() => {
        consultarFiltroModelo(criteriosFiltroModelo.get(campo), valor);
    }, 300);
});

// Select and numeric range filters request results as soon as a value is chosen.
filtroValorModelo.addEventListener('change', event => {
    const campo = filtroCampoModelo.value;
    const modo = fields.find(([key]) => key === campo)?.[2];
    if (modo === 'text' || campo === 'todos') return;

    ++solicitudFiltroActual;
    clearTimeout(temporizadorFiltroTexto);
    const valor = event.target.value;
    if (!valor) return;

    consultarFiltroModelo(criteriosFiltroModelo.get(campo), valor);
});

// Changing the field or clearing the filter cancels pending text searches.
filtroCampoModelo.addEventListener('change', () => {
    ++solicitudFiltroActual;
    clearTimeout(temporizadorFiltroTexto);
});
document.getElementById('clear-filter').addEventListener('click', () => {
    ++solicitudFiltroActual;
    clearTimeout(temporizadorFiltroTexto);
});
