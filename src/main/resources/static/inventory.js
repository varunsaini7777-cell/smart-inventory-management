const tools = document.querySelector('.tools');
if (tools && document.querySelector('tbody')) {
    tools.hidden = false;
    const search = tools.querySelector('input');
    const statusFilter = tools.querySelector('select');
    const sort = document.querySelector('#sort');
    const body = document.querySelector('tbody');
    const rows = Array.from(body.rows);
    const nameOf = row => row.cells[0].querySelector("a").textContent;

    function filterRows() {
        const term = search.value.trim().toLowerCase();
        let count = 0;
        for (const row of rows) {
            row.hidden = !row.cells[0].textContent.toLowerCase().includes(term) ||
                (statusFilter.value !== '' && statusFilter.value !== row.cells[1].textContent.trim());
            if (!row.hidden) count++;
        }
        document.querySelector('.count').textContent = count
            ? count + ' of ' + rows.length + ' items' : 'No matches. Try another name or stock level.';
    }

    function sortRows() {
        rows.sort((a, b) => {
            if (sort.value === 'qty') return a.dataset.qty - b.dataset.qty;
            if (sort.value === 'value') return b.dataset.value - a.dataset.value;
            return nameOf(a).localeCompare(nameOf(b), undefined, {numeric: true});
        });
        body.append(...rows);
    }

    search.addEventListener('input', filterRows);
    statusFilter.addEventListener('change', filterRows);
    sort.addEventListener('change', sortRows);
    sortRows();
    filterRows();
    body.addEventListener('submit', event => {
        const name = nameOf(event.target.closest('tr'));
        if (!confirm('Archive “' + name + '”? This removes its stock from inventory and keeps its history.')) event.preventDefault();
    });
}

const metric = document.querySelector('#metric');
if (metric) {
    const bars = Array.from(document.querySelectorAll('.bar'));
    const rupees = new Intl.NumberFormat('en-IN', {style: 'currency', currency: 'INR'});
    metric.hidden = !bars.length;
    metric.addEventListener('change', () => {
        const amount = bar => Number(bar.dataset[metric.value]);
        bars.sort((a, b) => amount(b) - amount(a));
        for (const bar of bars) {
            const progress = bar.querySelector('progress');
            progress.max = amount(bars[0]) || 1;
            progress.value = amount(bar);
            bar.querySelector('b').textContent = metric.value === 'qty' ? amount(bar) : rupees.format(amount(bar));
        }
        document.querySelector('#bars').append(...bars);
    });
}

const item = document.querySelector('[data-sale]');
if (item) {
    const quantity = item.form.elements.quantity;
    function preview() {
        const stock = Number(item.selectedOptions[0]?.dataset.stock);
        const sale = item.dataset.sale === 'true';
        const max = sale ? stock : 2147483647 - stock;
        quantity.max = Number.isFinite(max) ? String(max) : '';
        item.form.querySelector('output').textContent = !item.value ? ''
            : !quantity.value ? stock + ' units available'
            : !quantity.validity.valid ? 'Enter a whole quantity from 1 to ' + max + '.'
            : 'Stock after update: ' + (stock + (sale ? -1 : 1) * quantity.valueAsNumber)
                + (sale ? ' · Sale total: ' + new Intl.NumberFormat('en-IN', {style:'currency', currency:'INR'})
                    .format(Number(item.selectedOptions[0].dataset.price) * quantity.valueAsNumber) : '');
    }
    item.form.addEventListener('input', preview);
    preview();
}
