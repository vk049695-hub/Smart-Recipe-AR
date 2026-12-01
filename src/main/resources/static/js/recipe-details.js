// Recipe details page.
document.addEventListener('DOMContentLoaded', async function () {
    const loading = document.getElementById('detail-loading');
    const errorBox = document.getElementById('detail-error');
    const content = document.getElementById('detail-content');
    const id = sraQueryParam('id');

    if (!id) {
        showError('No recipe selected. Open a recipe from the recommendations page.');
        return;
    }

    try {
        const [detail, ingredients, steps] = await Promise.all([
            sraApi('/api/recipes/' + id),
            sraApi('/api/recipes/' + id + '/ingredients'),
            sraApi('/api/recipes/' + id + '/steps')
        ]);
        render(detail, ingredients, steps);
    } catch (e) {
        showError(e.status === 404
            ? 'Recipe not found (id ' + id + '). Open a recipe from the recommendations page.'
            : e.message);
    }

    function showError(message) {
        loading.classList.add('d-none');
        errorBox.textContent = message;
        errorBox.classList.remove('d-none');
    }

    function render(detail, ingredients, steps) {
        loading.classList.add('d-none');
        content.classList.remove('d-none');

        const dishEmoji = sraEmoji((detail.ingredients || []).filter(function (i) {
            return i.category === 'VEGETABLE' && !i.optional;
        }).map(function (i) { return i.name; })[0]);

        document.getElementById('dish-emoji').textContent = dishEmoji;
        document.getElementById('dish-name').textContent = detail.name;
        document.getElementById('dish-time').textContent = '\u23F1 ' + sraFormatTime(detail.preparationTime);
        const diffEl = document.getElementById('dish-difficulty');
        diffEl.textContent = detail.difficulty;
        diffEl.classList.add('difficulty-' + detail.difficulty);
        document.getElementById('dish-description').textContent = detail.description || '';
        document.getElementById('btn-ar').href = 'ar-cooking.html?id=' + detail.id;

        const available = sraAvailableNames();
        const ingList = document.getElementById('ingredients-list');
        ingList.innerHTML = '';
        ingredients.forEach(function (ing) {
            const isAvailable = available.includes(ing.name.toLowerCase());
            let statusChip;
            if (ing.optional) {
                statusChip = '<span class="chip chip-optional">Optional</span>';
            } else if (isAvailable) {
                statusChip = '<span class="chip chip-match">Available</span>';
            } else {
                statusChip = '<span class="chip chip-missing">Need to add</span>';
            }
            const col = document.createElement('div');
            col.className = 'col';
            col.innerHTML =
                '<div class="d-flex align-items-center gap-2 border rounded-3 p-2">' +
                '  <span class="ing-emoji" style="font-size:1.5rem"></span>' +
                '  <div class="flex-grow-1">' +
                '    <div class="fw-semibold small"></div>' +
                '    <div class="text-muted" style="font-size:.78rem"></div>' +
                '  </div>' + statusChip +
                '</div>';
            col.querySelector('.ing-emoji').textContent = sraEmoji(ing.name);
            col.querySelectorAll('.fw-semibold')[0].textContent = ing.name;
            col.querySelector('.text-muted').textContent =
                ing.quantity + ' ' + (ing.unit === '-' ? '' : ing.unit);
            ingList.appendChild(col);
        });

        const stepsList = document.getElementById('steps-list');
        stepsList.innerHTML = '';
        steps.forEach(function (step) {
            const div = document.createElement('div');
            div.className = 'step-item';
            div.innerHTML =
                '<div class="step-num"></div>' +
                '<div><div class="instruction"></div>' +
                '<div class="text-muted small mt-1">&#9201; approx. ' + sraFormatDuration(step.durationSeconds) + '</div></div>';
            div.querySelector('.step-num').textContent = step.stepNumber;
            div.querySelector('.instruction').textContent = step.instruction;
            stepsList.appendChild(div);
        });
    }
});
