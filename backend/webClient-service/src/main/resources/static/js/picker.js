document.querySelectorAll('.picker-search input').forEach(function (input) {
    input.addEventListener('keydown', function (e) {
        if (e.key !== 'Enter') return;
        e.preventDefault();
        const boton = input.closest('.picker-search').querySelector('button[type=submit]');
        input.form.requestSubmit(boton);   // envía como si se hubiera apretado ese botón
    });
});