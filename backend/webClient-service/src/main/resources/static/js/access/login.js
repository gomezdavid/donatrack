(function () {
    "use strict";
    document
        .querySelectorAll("[data-password-toggle]")
        .forEach(
            function (button)
            {
                button.addEventListener(
                    "click",
                    function ()
                    {
                        const wrapper = button.closest(".password-wrapper");
                        const input = wrapper ? wrapper.querySelector(".form-input") : null;

                        if (!input) return;
                        const show = input.type === "password";
                        input.type = show ? "text" : "password";

                        button.setAttribute(
                            "aria-label",
                            show ? "Ocultar contraseña" : "Mostrar contraseña"
                        );

                        button.setAttribute(
                            "title",
                            show ? "Ocultar contraseña" : "Mostrar contraseña"
                        );

                        const eye = button.querySelector('[data-icon="eye"]');
                        const eyeOff = button.querySelector('[data-icon="eye-off"]');

                        if (eye && eyeOff) {
                            eye.hidden = show;
                            eyeOff.hidden = !show;
                        }
                    }
                );

                document.querySelector('form').addEventListener('submit', e => {
                    const btn = e.target.querySelector('button[type=submit]');
                    btn.disabled = true;
                    btn.textContent = 'Enviando...';
                });
            }
        );
})();