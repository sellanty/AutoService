const $ = id => document.getElementById(id);
const statusNames = {
    CREATED: 'Создан', IN_PROGRESS: 'В работе', COMPLETED: 'Завершён', CANCELLED: 'Отменён'
};
const statusActions = { IN_PROGRESS: 'Начать', COMPLETED: 'Завершить', CANCELLED: 'Отменить' };
const money = new Intl.NumberFormat('ru-RU', { style: 'currency', currency: 'RUB' });
let customers = [], vehicles = [], repairs = [];

async function api(path, method = 'GET', body) {
    const options = { method, headers: { Accept: 'application/json' } };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const response = await fetch('/api' + path, options);
    if (!response.ok) {
        const error = await response.json().catch(() => ({}));
        throw new Error(error.message || `Ошибка HTTP ${response.status}`);
    }
    return response.status === 204 ? null : response.json();
}

function message(text, error = false) {
    $('message').textContent = text;
    $('message').classList.toggle('error', error);
}

// textContent prevents customer-entered text from being treated as HTML.
function element(tag, text = '', className = '') {
    const node = document.createElement(tag);
    node.textContent = text;
    node.className = className;
    return node;
}

function renderRows(id, items, columns, cells) {
    const tbody = $(id);
    tbody.replaceChildren();
    if (!items.length) {
        const row = element('tr');
        const cell = element('td', 'Нет записей', 'empty');
        cell.colSpan = columns;
        row.append(cell);
        tbody.append(row);
        return;
    }
    for (const item of items) {
        const row = element('tr');
        for (const value of cells(item)) {
            const cell = element('td');
            if (value instanceof Node) cell.append(value);
            else cell.textContent = value ?? '—';
            row.append(cell);
        }
        tbody.append(row);
    }
}

function selectOptions(id, items, label, placeholder) {
    const select = $(id);
    const previous = select.value;
    const first = new Option(placeholder, '', true, true);
    first.disabled = true;
    select.replaceChildren(first, ...items.map(item => new Option(label(item), item.id)));
    if (items.some(item => String(item.id) === previous)) select.value = previous;
}

function vehicleName(vehicle) {
    return vehicle ? `${vehicle.brand} ${vehicle.model} · ${vehicle.plate}` : '—';
}

function statusBadge(status) {
    return element('span', statusNames[status] || status, 'badge ' + status);
}

function actionButton(label, action, className = 'secondary') {
    const button = element('button', label, 'small ' + className);
    button.type = 'button';
    button.addEventListener('click', async () => {
        button.disabled = true;
        try { await action(); }
        catch (error) { message(error.message, true); }
        finally { button.disabled = false; }
    });
    return button;
}

function vehicleActions(vehicle) {
    const actions = element('div', '', 'actions');
    actions.append(actionButton('История', () => showHistory(vehicle)));
    actions.append(actionButton('Удалить', async () => {
        if (confirm(`Удалить ${vehicleName(vehicle)}?`)) {
            await api(`/vehicles/${vehicle.id}`, 'DELETE');
            await refresh('Автомобиль удалён');
        }
    }, 'danger'));
    return actions;
}

function repairActions(repair) {
    const actions = element('div', '', 'actions');
    for (const status of repair.allowedStatuses) {
        actions.append(actionButton(statusActions[status] || status, async () => {
            await api(`/repairs/${repair.id}/status`, 'PATCH', { status });
            await refresh('Статус заказа изменён');
        }, status === 'CANCELLED' ? 'danger' : ''));
    }
    if (!actions.children.length) actions.textContent = '—';
    return actions;
}

async function showHistory(vehicle) {
    const history = await api(`/vehicles/${vehicle.id}/history`);
    $('history-title').textContent = 'История: ' + vehicleName(vehicle);
    renderRows('history-rows', history, 5, order => [order.id, order.description, order.date,
        money.format(order.cost), statusBadge(order.status)]);
    $('history-dialog').showModal();
}

async function refresh(text = 'Данные обновлены') {
    const [newCustomers, newVehicles, newRepairs, totals] = await Promise.all([
        api('/customers'), api('/vehicles'), api('/repairs'), api('/repairs/revenue')
    ]);
    customers = newCustomers;
    vehicles = newVehicles;
    repairs = newRepairs;
    $('customer-count').textContent = customers.length;
    $('vehicle-count').textContent = vehicles.length;
    $('active-count').textContent = repairs.filter(order => order.active).length;
    $('revenue').textContent = money.format(totals.revenue);
    renderRows('customer-rows', customers, 3, customer => [customer.id, customer.name, customer.phone]);
    renderRows('vehicle-rows', vehicles, 6, vehicle => [vehicle.id, `${vehicle.brand} ${vehicle.model}`, vehicle.year,
        vehicle.plate, customers.find(customer => customer.id === vehicle.customerId)?.name, vehicleActions(vehicle)]);
    renderRows('repair-rows', repairs, 7, order => [order.id, vehicleName(vehicles.find(vehicle => vehicle.id === order.vehicleId)),
        order.description, order.date, money.format(order.cost), statusBadge(order.status), repairActions(order)]);
    selectOptions('customer-select', customers, customer => `${customer.id} · ${customer.name}`, 'Выберите клиента');
    selectOptions('vehicle-select', vehicles, vehicleName, 'Выберите автомобиль');
    message(text);
}

function connectForm(id, path, convert, success) {
    const form = $(id);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const button = form.querySelector('button');
        button.disabled = true;
        try {
            const data = Object.fromEntries(new FormData(form));
            await api(path, 'POST', convert(data));
            form.reset();
            await refresh(success);
        } catch (error) { message(error.message, true); }
        finally { button.disabled = false; }
    });
}

connectForm('customer-form', '/customers', data => data, 'Клиент добавлен');
connectForm('vehicle-form', '/vehicles', data => ({ ...data, customerId: Number(data.customerId), year: Number(data.year) }), 'Автомобиль добавлен');
connectForm('repair-form', '/repairs', data => ({ ...data, vehicleId: Number(data.vehicleId) }), 'Заказ создан');
$('close-history').addEventListener('click', () => $('history-dialog').close());
$('refresh').addEventListener('click', () => refresh().catch(error => message(error.message, true)));
refresh().catch(error => message(error.message, true));
