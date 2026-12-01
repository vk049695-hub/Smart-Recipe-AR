// Recipe recommendations page.
document.addEventListener('DOMContentLoaded', async function () {
    const grid = document.getElementById('recipes-grid');
    const note = document.getElementById('mode-note');
    const myIngredients = sraGetIngredients();

    function difficultyChip(difficulty) {
        return '<span class="chip difficulty-' + sraPretty(difficulty) + '">' + sraPretty(difficulty) + '</span>';
    }

    function dishGradient(id) {
        const palettes = [
            'linear-gradient(135deg,#e8f5e9,#fff8e1)',
            'linear-gradient(135deg,#e3f2fd,#fce4ec)',
            'linear-gradient(135deg,#fff8e1,#fce4ec)',
            'linear-gradient(135deg,#ede7f6,#e8f5e9)'
        ];
        return palettes[id % palettes.length];
    }

    function dishEmoji(vegetableList) {
        const first = (vegetableList && vegetableList.length) ? vegetableList[0] : null;
        return sraEmoji(first);
    }

    function matchCard(result) {
        const matchedChips = result.matchedVegetables.map(function (n) {
            return '<span class="chip chip-match">' + sraEmoji(n) + ' ' + n + '</span>';
        }).join('');
        const missingChips = result.missingVegetables.map(function (n) {
            return '<span class="chip chip-missing">' + sraEmoji(n) + ' ' + n + '</span>';
        }).join('');
        const additionalChips = result.additionalIngredients.map(function (i) {
            return '<span class="chip chip-additional">' + sraEmoji(i.name) + ' ' + i.name + ' (' + i.quantity + ' ' + i.unit + ')</span>';
        }).join('');

        const matchColor = result.matchPercent >= 80 ? 'text-bg-success'
            : result.matchPercent >= 50 ? 'text-bg-warning' : 'text-bg-secondary';

        return '' +
            '<div class="col">' +
            '  <div class="sra-card h-100 d-flex flex-column">' +
            '    <div class="sra-dish-img" style="background:' + dishGradient(result.id || 0) + '">' + dishEmoji(result.matchedVegetables.concat(result.missingVegetables)) + '</div>' +
            '    <div class="p-3 d-flex flex-column flex-grow-1">' +
            '      <div class="d-flex justify-content-between align-items-center">' +
            '        <h5 class="section-title mb-0">' + result.name + '</h5>' +
            '        <span class="badge match-badge ' + matchColor + '">' + result.matchPercent + '%</span>' +
            '      </div>' +
            '      <div class="d-flex gap-2 mt-2 mb-2">' +
            '        <span class="chip chip-optional">&#9200; ' + sraFormatTime(result.preparationTime) + '</span>' +
            difficultyChip(result.difficulty) +
            '      </div>' +
            '      <p class="text-muted small">' + (result.description || '') + '</p>' +
            '      <div class="small mb-1"><strong>Matching:</strong> ' + (matchedChips || '<em>none</em>') + '</div>' +
            '      <div class="small mb-1"><strong>Missing:</strong> ' + (missingChips || '<em>none</em>') + '</div>' +
            '      <div class="small mb-3"><strong>Additional needed:</strong> ' + (additionalChips || '<em>none</em>') + '</div>' +
            '      <a href="recipe-details.html?id=' + result.id + '" class="btn btn-sra mt-auto">View Recipe</a>' +
            '    </div>' +
            '  </div>' +
            '</div>';
    }

    function browseCard(recipe) {
        const vegChips = (recipe.vegetables || []).map(function (n) {
            return '<span class="chip chip-match">' + sraEmoji(n) + ' ' + n + '</span>';
        }).join('');
        return '' +
            '<div class="col">' +
            '  <div class="sra-card h-100 d-flex flex-column">' +
            '    <div class="sra-dish-img" style="background:' + dishGradient(recipe.id || 0) + '">' + dishEmoji(recipe.vegetables) + '</div>' +
            '    <div class="p-3 d-flex flex-column flex-grow-1">' +
            '      <h5 class="section-title mb-0">' + recipe.name + '</h5>' +
            '      <div class="d-flex gap-2 mt-2 mb-2">' +
            '        <span class="chip chip-optional">&#9200; ' + sraFormatTime(recipe.preparationTime) + '</span>' +
            difficultyChip(recipe.difficulty) +
            '      </div>' +
            '      <p class="text-muted small">' + (recipe.description || '') + '</p>' +
            '      <div class="small mb-3"><strong>Needs vegetables:</strong> ' + (vegChips || '<em>none</em>') + '</div>' +
            '      <a href="recipe-details.html?id=' + recipe.id + '" class="btn btn-sra mt-auto">View Recipe</a>' +
            '    </div>' +
            '  </div>' +
            '</div>';
    }

    try {
        if (myIngredients.length > 0) {
            note.innerHTML = 'Matching recipes for <strong>' +
                myIngredients.map(function (i) { return sraPretty(i.name); }).join(', ') +
                '</strong>. <a href="ingredients.html">Edit list</a>';
            const results = await sraApi('/api/recipes/recommend', {
                method: 'POST',
                body: { ingredients: myIngredients.map(function (i) { return i.name; }) }
            });
            grid.innerHTML = '';
            if (results.length === 0) {
                grid.innerHTML = '<div class="col-12"><div class="sra-card p-4 text-center text-muted">' +
                    'No recipes match your ingredients yet. Try adding more vegetables.' +
                    '</div></div>';
            } else {
                results.forEach(function (r) {
                    grid.insertAdjacentHTML('beforeend', matchCard(r));
                });
            }
        } else {
            note.innerHTML = 'Browsing all recipes. Add ingredients on the <a href="scanner.html">Scanner</a> page to get personalized matches.';
            const all = await sraApi('/api/recipes');
            grid.innerHTML = '';
            all.forEach(function (r) {
                grid.insertAdjacentHTML('beforeend', browseCard(r));
            });
        }
    } catch (e) {
        grid.innerHTML = '<div class="col-12"><div class="alert alert-danger">' + e.message + '</div></div>';
        sraToast(e.message, 'error');
    }
});
