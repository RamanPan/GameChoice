"use strict";
const invalidField = document.querySelector('input[aria-invalid="true"]');
if (invalidField) invalidField.focus();

document.querySelectorAll('img[data-cover-fallback]').forEach(image => { const fallback = () => { const path = image.dataset.coverFallback; if (path) { delete image.dataset.coverFallback; image.src = path; } }; image.addEventListener('error', fallback); if (image.complete && image.naturalWidth === 0) fallback(); });
document.querySelectorAll('form[data-confirm]').forEach(form => form.addEventListener('submit', event => { if (!window.confirm(form.dataset.confirm)) event.preventDefault(); }));
