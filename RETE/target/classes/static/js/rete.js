// ===== Script compartido RETE / AbModel =====

// Tema: guarda la preferencia en localStorage y permite alternarla desde cualquier pantalla.
(function () {
    const temaGuardado = localStorage.getItem('rete-tema');
    const temaInicial = temaGuardado === 'dark' ? 'dark' : 'light';
    document.documentElement.setAttribute('data-theme', temaInicial);

    // Estilos universales para pantallas que no usan el archivo rete.css compartido.
    if (!document.getElementById('rete-tema-estilos')) {
        const estilos = document.createElement('style');
        estilos.id = 'rete-tema-estilos';
        estilos.textContent = `
            html[data-theme="dark"] { color-scheme: dark; --azul:#315c85; --azul-oscuro:#244866; --turquesa:#55b9c2; --turquesa-oscuro:#79cad1; --gris-texto:#c7d0dc; --gris-card:#202938; --borde:#445166; }
            html[data-theme="dark"] body { background:#121827 !important; color:#e8edf5 !important; }
            html[data-theme="dark"] main { color:#e8edf5; }
            html[data-theme="dark"] .tarjeta, html[data-theme="dark"] .menu-nav,
            html[data-theme="dark"] .modal-caja, html[data-theme="dark"] .taller,
            html[data-theme="dark"] fieldset, html[data-theme="dark"] #info-sesion,
            html[data-theme="dark"] table { background:#1b2332 !important; color:#e8edf5; }
            html[data-theme="dark"] input, html[data-theme="dark"] select,
            html[data-theme="dark"] textarea { background:#252f40; color:#e8edf5; border-color:#445166; }
            html[data-theme="dark"] .avatar { background:#202938; border-color:#445166; }
            html[data-theme="dark"] .menu-nav a, html[data-theme="dark"] .menu-usuario,
            html[data-theme="dark"] .menu-salir { color:#e8edf5; }
            html[data-theme="dark"] .menu-nav a:hover { background:#29364a; }
            html[data-theme="dark"] table, html[data-theme="dark"] th, html[data-theme="dark"] td { border-color:#445166; }
        `;
        document.head.appendChild(estilos);
    }

    const configurarBoton = () => {
        if (document.getElementById('btn-tema')) return;

        const boton = document.createElement('button');
        boton.type = 'button';
        boton.id = 'btn-tema';
        boton.className = 'theme-toggle';
        boton.setAttribute('aria-label', 'Activar modo oscuro');
        boton.title = 'Cambiar modo claro/oscuro';

        const actualizarBoton = () => {
            const oscuro = document.documentElement.getAttribute('data-theme') === 'dark';
            boton.textContent = oscuro ? '☀️ Claro' : '🌙 Oscuro';
            boton.setAttribute('aria-label', oscuro ? 'Activar modo claro' : 'Activar modo oscuro');
            boton.setAttribute('aria-pressed', String(oscuro));
        };

        boton.addEventListener('click', () => {
            const nuevoTema = document.documentElement.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
            document.documentElement.setAttribute('data-theme', nuevoTema);
            localStorage.setItem('rete-tema', nuevoTema);
            actualizarBoton();
        });

        actualizarBoton();
        // El botón se coloca sobre todas las pantallas como un control fijo.
        document.body.appendChild(boton);
    };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', configurarBoton);
    } else {
        configurarBoton();
    }
})();

// Estilo visual del botón de tema, independiente de la hoja CSS compartida.
const estiloBotonTema = document.createElement('style');
estiloBotonTema.textContent = `
    .theme-toggle {
        position: fixed;
        right: 18px;
        bottom: 18px;
        z-index: 9999;
        min-width: 98px;
        height: 38px;
        border: 1px solid rgba(255,255,255,.65);
        border-radius: 999px;
        background: #0b3a63;
        color: #fff;
        font: 600 12px/1 'Inter', Arial, sans-serif;
        cursor: pointer;
        box-shadow: 0 4px 12px rgba(0,0,0,.35);
    }
    html[data-theme="dark"] .theme-toggle {
        background: #55b9c2;
        color: #101827;
        border-color: #a8dde2;
    }
    .theme-toggle:hover { filter: brightness(1.12); }
    .theme-toggle:focus-visible { outline: 2px solid #fff; outline-offset: 2px; }
`;
document.head.appendChild(estiloBotonTema);

// Menú hamburguesa: abrir/cerrar, cerrar al hacer clic fuera o con Escape
(function () {
    const btn = document.getElementById('btn-menu');
    const menu = document.getElementById('menu-nav');
    if (btn && menu) {
        const cerrar = () => {
            menu.classList.remove('abierto');
            btn.setAttribute('aria-expanded', 'false');
        };
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const abierto = menu.classList.toggle('abierto');
            btn.setAttribute('aria-expanded', abierto);
        });
        document.addEventListener('click', (e) => { if (!menu.contains(e.target)) cerrar(); });
        document.addEventListener('keydown', (e) => { if (e.key === 'Escape') cerrar(); });
    }

    // Nombre y rol del usuario en la cabecera del menú (si hay sesión iniciada)
    let usuario = null;
    try { usuario = JSON.parse(sessionStorage.getItem('usuario')); } catch (e) {}
    if (usuario) {
        const nombre = document.getElementById('menu-nombre');
        const rol = document.getElementById('menu-rol');
        const datosUsuario = usuario.datos || usuario;
        if (nombre && (datosUsuario.nombre || usuario.nombre)) {
            nombre.textContent = datosUsuario.nombre || usuario.nombre;
        }
        if (rol && (datosUsuario.rol || usuario.rol)) {
            const rolUsuario = datosUsuario.rol || usuario.rol;
            rol.textContent = (rolUsuario === 'ADMIN') ? 'Administrador' : 'Estudiante';
        }
    }
})();

// Misma lógica que index.html
function cerrarSesion() {
    sessionStorage.removeItem('usuario');
    window.location.href = 'index.html';
}
