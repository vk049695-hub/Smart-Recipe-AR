// Home page: render supported vegetable chips from the API.
document.addEventListener('DOMContentLoaded', async function () {
    const container = document.getElementById('supported-chips');
    try {
        const ingredients = await sraApi('/api/ingredients?category=VEGETABLE');
        container.innerHTML = '';
        ingredients.forEach(function (ing) {
            const chip = document.createElement('span');
            chip.className = 'chip chip-match';
            chip.innerHTML = sraEmoji(ing.name) + ' ' + sraPretty(ing.name);
            container.appendChild(chip);
        });
    } catch (e) {
        container.innerHTML = '<span class="text-danger small">' + e.message + '</span>';
    }
});
