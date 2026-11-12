"use strict";
const scenarioForm = document.querySelector("[data-scenario-form]");
if (scenarioForm) {
    const panels = [...scenarioForm.querySelectorAll("[data-code]")];
    const genres = scenarioForm.querySelector("#preferredGenreIds");
    const updateHints = () => {
        const active = panels.filter(panel => panel.querySelector("[data-goal-enabled]").checked).length;
        scenarioForm.querySelector("[data-active-count]").textContent = String(active);
        scenarioForm.querySelector("[data-count-warning]").hidden = active >= 6;
        panels.forEach(panel => {
            const enabled = panel.querySelector("[data-goal-enabled]").checked;
            const values = [...panel.querySelectorAll("[data-goal-target],[data-goal-min],[data-goal-max]")];
            const configured = enabled || values.some(input => input.value !== "") || panel.querySelector("[data-goal-weight]").value !== "1";
            panel.classList.toggle("criterion-off", !enabled);
            values.forEach(input => { input.required = configured; input.setCustomValidity(""); });
            const low = panel.querySelector("[data-goal-min]");
            const high = panel.querySelector("[data-goal-max]");
            if (low && high && low.value !== "" && high.value !== "" && Number(low.value) > Number(high.value)) {
                high.setCustomValidity("Lmax должен быть не меньше Lmin.");
            }
        });
        const genrePanel = panels.find(panel => panel.dataset.code === "GENRE_MATCH");
        const genreEnabled = genrePanel.querySelector("[data-goal-enabled]").checked;
        genres.required = genreEnabled;
        scenarioForm.querySelector("[data-genre-warning]").hidden = !genreEnabled || genres.selectedOptions.length > 0;
    };
    scenarioForm.addEventListener("input", updateHints);
    scenarioForm.addEventListener("change", updateHints);
    updateHints();
}
