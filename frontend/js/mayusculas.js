(() => {
    const esCampoTexto = (elemento) => {
        if (elemento instanceof HTMLTextAreaElement) return true;
        if (!(elemento instanceof HTMLInputElement)) return false;
        return ['text', 'search', 'email', 'tel', 'url'].includes(elemento.type);
    };

    document.addEventListener('input', (evento) => {
        const campo = evento.target;
        if (!esCampoTexto(campo) || campo.readOnly || campo.disabled || evento.isComposing) return;

        const valorOriginal = campo.value;
        let inicio = null;
        let fin = null;
        try {
            inicio = campo.selectionStart;
            fin = campo.selectionEnd;
        } catch (_) {
            // Los campos de correo no exponen la selección en todos los navegadores.
        }
        const valorMayusculas = valorOriginal.toLocaleUpperCase('es-MX');
        if (valorOriginal === valorMayusculas) return;

        campo.value = valorMayusculas;
        if (inicio !== null && fin !== null) {
            try {
                campo.setSelectionRange(
                    valorOriginal.slice(0, inicio).toLocaleUpperCase('es-MX').length,
                    valorOriginal.slice(0, fin).toLocaleUpperCase('es-MX').length
                );
            } catch (_) {
                // Algunos navegadores no permiten fijar selección en campos de correo.
            }
        }
    }, true);
})();
