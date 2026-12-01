// My Ingredients page: edit the ingredient list saved by the scanner.
document.addEventListener('DOMContentLoaded', function () {
    const cardsEl = document.getElementById('ingredient-cards');
    const selectEl = document.getElementById('manual-select');
    const qtyEl = document.getElementById('manual-qty');
    const addBtn = document.getElementById('btn-add');
    const clearBtn = document.getElementById('btn-clear');
    const findBtn = document.getElementById('btn-find');
    let allIngredients = [];

    function render() {
        const list = sraGetIngredients();
        sraUpdateBadge();

        if (list.length === 0) {
            cardsEl.innerHTML =
                '<div class="col"><div class="sra-card p-4 text-center text-muted">' +
                'Your ingredient list is empty. Go to the <a href="scanner.html">Scanner</a> to detect vegetables, ' +
                'or add them manually here.</div></div>';
        } else {
            cardsEl.innerHTML = '';
            list.forEach(function (item) {
                const col = document.createElement('div');
                col.className = 'col';
                col.innerHTML =
                    '<div class="sra-card p-3 d-flex align-items-center gap-3">' +
                    '  <div class="ing-emoji"></div>' +
                    '  <div class="flex-grow-1">' +
                    '    <div class="fw-semibold"></div>' +
                    '    <input class="form-control form-control-sm qty-input mt-1" style="max-width:130px">' +
                    '  </div>' +
                    '  <button class="btn btn-outline-danger btn-sm remove-btn">Remove</button>' +
                    '</div>';
                col.querySelector('.ing-emoji').textContent = sraEmoji(item.name);
                col.querySelector('.fw-semibold').textContent = item.name;
                const qtyInput = col.querySelector('.qty-input');
                qtyInput.value = item.qty || '1';
                qtyInput.setAttribute('aria-label', 'Quantity for ' + item.name);
                qtyInput.addEventListener('change', function () {
                    sraSetQty(item.name, qtyInput.value.trim() || '1');
                });
                col.querySelector('.remove-btn').addEventListener('click', function () {
                    sraRemoveIngredient(item.name);
                    sraToast(item.name + ' removed from your list', 'info');
                    render();
                });
                cardsEl.appendChild(col);
            });
        }
    }

    async function loadAllIngredients() {
        try {
            allIngredients = await sraApi('/api/ingredients');
            const groups = {};
            allIngredients.forEach(function (ing) {
                if (!groups[ing.category]) groups[ing.category] = [];
                groups[ing.category].push(ing);
            });
            const order = ['VEGETABLE', 'AROMATIC', 'HERB', 'SPICE', 'OIL', 'GRAIN', 'DAIRY', 'OTHER'];
            selectEl.innerHTML = '<option value="">Choose an ingredient...</option>';
            order.forEach(function (cat) {
                if (!groups[cat]) return;
                const optgroup = document.createElement('optgroup');
                optgroup.label = cat.charAt(0) + cat.slice(1).toLowerCase();
                groups[cat].forEach(function (ing) {
                    const opt = document.createElement('option');
                    opt.value = ing.name;
                    opt.textContent = sraEmoji(ing.name) + '  ' + ing.name;
                    optgroup.appendChild(opt);
                });
                selectEl.appendChild(optgroup);
            });
        } catch (e) {
            selectEl.innerHTML = '<option value="">Could not load ingredients: ' + e.message + '</option>';
        }
    }

    addBtn.addEventListener('click', function () {
        const name = selectEl.value;
        if (!name) {
            sraToast('Please choose an ingredient first.', 'warning');
            return;
        }
        const qty = qtyEl.value.trim() || '1';
        if (sraAddIngredient(name, qty)) {
            sraToast(sraPretty(name) + ' added', 'success');
            render();
        } else {
            sraToast(name + ' is already in your list', 'info');
        }
        selectEl.value = '';
    });

    clearBtn.addEventListener('click', function () {
        sraClearIngredients();
        sraToast('Ingredient list cleared', 'info');
        render();
    });

    findBtn.addEventListener('click', function (e) {
        if (sraGetIngredients().length === 0) {
            e.preventDefault();
            sraToast('Add at least one ingredient to get recommendations.', 'warning');
        }
    });

    render();
    loadAllIngredients();
});
