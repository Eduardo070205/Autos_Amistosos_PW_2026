'use strict';

const vehicleFields = [
    ['ID_Vehiculo', 'ID del vehículo', 'text'],
    ['Numero_Serie', 'Número de serie (VIN)', 'text'],
    ['ID_Modelo', 'ID del modelo', 'text'],
    ['Fecha_Fabricacion', 'Fecha de fabricación', 'text'],
    ['Precio', 'Precio', 'range'],
    ['Kilometraje', 'Kilometraje (km)', 'range'],
    ['Fecha_Entrada', 'Fecha de entrada', 'text'],
    ['Tipo', 'Tipo', 'option'],
    ['Estado', 'Estado', 'option']
];

const vehicleEntries = iniciarFiltroCatalogo({
    fields: vehicleFields,
    predefinedOptions: {
        Precio: [
            ['0:99999.99', 'Menos de $100,000'],
            ['100000:249999.99', '$100,000 a menos de $250,000'],
            ['250000:499999.99', '$250,000 a menos de $500,000'],
            ['500000:99999999.99', '$500,000 o más']
        ],
        Kilometraje: [
            ['0', '0 km'],
            ['1:49999', '1 a 49,999 km'],
            ['50000:99999', '50,000 a 99,999 km'],
            ['100000:2147483647', '100,000 km o más']
        ],
        Tipo: ['Nuevo', 'Usado'].map(value => [value, value]),
        Estado: ['Disponible', 'Reservado', 'Vendido'].map(value => [value, value])
    },
    rowsId: 'vehicle-rows',
    dataKey: 'vehiculo',
    emptyId: 'empty-vehicles',
    plural: 'vehículos',
    emptyMessage: 'Aún no hay vehículos para mostrar.'
});

const vehicleDialog = u('#vehicle-details-dialog').first();
vehicleEntries.forEach(({element, data}) => {
    u(element).find('[data-detalles]').on('click', () => {
        const list = u('#vehicle-details').empty();
        vehicleFields.forEach(([key, label]) => {
            const term = u('<dt>').text(label);
            const value = key === 'Precio' ? '$' + Number(data[key]).toFixed(2) : data[key];
            const description = u('<dd>').text(value);
            list.append([term.first(), description.first()]);
        });
        vehicleDialog.showModal();
    });
});

const modalBajaVehiculo = document.getElementById('eliminar-vehiculo-modal');
const idBajaVehiculo = document.getElementById('eliminar-vehiculo-id');
const confirmarBajaVehiculo = document.getElementById('confirmar-baja-vehiculo');
const idVehiculoValido = () => /^[A-Za-z0-9]{6}$/.test(idBajaVehiculo.value);

modalBajaVehiculo.addEventListener('show.bs.modal', event => {
    idBajaVehiculo.value = event.relatedTarget?.dataset.id ?? '';
    confirmarBajaVehiculo.disabled = !idVehiculoValido();
    document.getElementById('eliminar-vehiculo-mensaje').textContent = idVehiculoValido()
        ? `\u00bfQuieres eliminar el veh\u00edculo ${idBajaVehiculo.value}?`
        : 'Selecciona un vehiculo para eliminar.';
});
modalBajaVehiculo.addEventListener('shown.bs.modal', () => {
    document.getElementById('cancelar-baja-vehiculo').focus();
});
modalBajaVehiculo.addEventListener('hidden.bs.modal', () => {
    idBajaVehiculo.value = '';
    confirmarBajaVehiculo.disabled = true;
});
document.getElementById('eliminar-vehiculo-form').addEventListener('submit', event => {
    if (!idVehiculoValido() || confirmarBajaVehiculo.disabled) {
        event.preventDefault();
    } else {
        confirmarBajaVehiculo.disabled = true;
    }
});

// Request filtered vehicle rows from the API and apply them to the table.
const filtroCampoVehiculo = document.getElementById('buscar-por');
const filtroValorVehiculo = document.getElementById('filter-container');
const estadoResultadosVehiculo = document.getElementById('results');
const filaSinVehiculos = document.getElementById('empty-vehicles');
const criteriosFiltroVehiculo = new Map([
    ['todos', 'todos'],
    [vehicleFields[0][0], 'id_vehiculo'],
    [vehicleFields[1][0], 'numero_serie'],
    [vehicleFields[2][0], 'id_modelo'],
    [vehicleFields[3][0], 'fecha_fabricacion'],
    [vehicleFields[4][0], 'precio'],
    [vehicleFields[5][0], 'kilometraje'],
    [vehicleFields[6][0], 'fecha_entrada'],
    [vehicleFields[7][0], 'tipo'],
    [vehicleFields[8][0], 'estado']
]);
let solicitudFiltroVehiculo = 0;
let temporizadorFiltroVehiculo;

async function consultarFiltroVehiculo(criterio, valor) {
    const solicitud = ++solicitudFiltroVehiculo;
    estadoResultadosVehiculo.textContent = 'Consultando vehiculos...';

    try {
        const parametros = new URLSearchParams({criterio, valor});
        const respuesta = await fetch(`../../backend/controllers/vehiculos_api.php?${parametros}`);
        const resultado = await respuesta.json();

        if (!respuesta.ok) {
            throw new Error(resultado.error || 'No se pudieron consultar los vehiculos.');
        }
        if (!Array.isArray(resultado.datos)) {
            throw new Error('La respuesta del servidor no tiene el formato esperado.');
        }
        if (solicitud !== solicitudFiltroVehiculo) return;

        const idsEncontrados = new Set(resultado.datos.map(vehiculo => String(vehiculo.ID_Vehiculo)));
        let visibles = 0;
        vehicleEntries.forEach(({element, data}) => {
            element.hidden = !idsEncontrados.has(String(data.ID_Vehiculo));
            if (!element.hidden) visibles++;
        });

        filaSinVehiculos.hidden = visibles > 0;
        filaSinVehiculos.firstElementChild.textContent = vehicleEntries.length
            ? 'No hay coincidencias.'
            : 'Aun no hay vehiculos para mostrar.';
        estadoResultadosVehiculo.textContent = `${visibles} de ${vehicleEntries.length} vehiculos`;
    } catch (error) {
        if (solicitud === solicitudFiltroVehiculo) {
            estadoResultadosVehiculo.textContent = error.message;
        }
    }
}

// Text searches wait briefly so typing sends one request after the pause.
filtroValorVehiculo.addEventListener('input', event => {
    ++solicitudFiltroVehiculo;
    clearTimeout(temporizadorFiltroVehiculo);

    const campo = filtroCampoVehiculo.value;
    const modo = campo === 'todos' ? 'text' : vehicleFields.find(([key]) => key === campo)?.[2];
    if (modo !== 'text') return;

    const valor = event.target.value.trim();
    if (!valor) return;
    temporizadorFiltroVehiculo = setTimeout(() => {
        consultarFiltroVehiculo(criteriosFiltroVehiculo.get(campo), valor);
    }, 300);
});

// Select and numeric range filters request results as soon as a value is chosen.
filtroValorVehiculo.addEventListener('change', event => {
    const campo = filtroCampoVehiculo.value;
    const modo = vehicleFields.find(([key]) => key === campo)?.[2];
    if (modo === 'text' || campo === 'todos') return;

    ++solicitudFiltroVehiculo;
    clearTimeout(temporizadorFiltroVehiculo);
    const valor = event.target.value;
    if (!valor) return;

    consultarFiltroVehiculo(criteriosFiltroVehiculo.get(campo), valor);
});

// Changing the field or clearing the filter cancels pending text searches.
filtroCampoVehiculo.addEventListener('change', () => {
    ++solicitudFiltroVehiculo;
    clearTimeout(temporizadorFiltroVehiculo);
});
document.getElementById('clear-filter').addEventListener('click', () => {
    ++solicitudFiltroVehiculo;
    clearTimeout(temporizadorFiltroVehiculo);
});
