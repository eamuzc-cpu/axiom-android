<div align="center">

<img src="docs/axiom/axiom-android.webp" alt="La app de AXIOM: el orbe se arma, escucha y recibe un pedido escrito" width="280">

# AXIOM para Android

**Un asistente que maneja tu teléfono con pedidos de voz o de texto. Un orbe al centro, un chat abajo y nada más.**

![Android](https://img.shields.io/badge/Android-11_o_superior-5EEAD4?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-A5B4FC?style=flat-square)
![Estado](https://img.shields.io/badge/estado-en_pruebas-FBBF24?style=flat-square)
[![Licencia](https://img.shields.io/badge/licencia-MIT-60A5FA?style=flat-square)](LICENSE)

[Video](docs/axiom/axiom-android.mp4) · [Compilar](#compilar) · [Antes de usarla](#antes-de-usarla) · [AXIOM para Windows](https://github.com/eamuzc-cpu/axiom)

<sub>Grabado en un emulador, al doble de velocidad.</sub>

</div>

Lee la pantalla, toca, escribe y cambia de app por ti, sin PC ni root. Usa el modelo que elijas: Gemini, Claude,
OpenAI u otro compatible.

<div align="center">
<img src="docs/axiom/pantallas.png" alt="El orbe en reposo, escuchando, un pedido escrito y el tema claro" width="860">
<br><sub>En reposo · Escuchando · Escribiendo un pedido · Tema claro</sub>
</div>

> [!NOTE]
> Versión 0.1, en pruebas. Está instalada en un teléfono real, pero todavía no se midió qué tan bien completa tareas.

> [!IMPORTANT]
> Es un derivado de [OpenPhoneUse](https://github.com/joungminsung/OpenPhoneUse), de joungminsung (MIT). La base
> técnica es de ese proyecto; su documentación original está en [`README.openphoneuse.md`](README.openphoneuse.md).

## Qué cambia respecto del original

- **Orbe de AXIOM al centro**, con estados de escucha, pensamiento, habla, confirmación y error.
- **Freno en español:** pagar, transferir, borrar y enviar piden confirmación también en apps en español. Incluye 22
  apps chilenas de banco y pago.
- **Códigos y contraseñas en español:** se ocultan los códigos de verificación y no se guardan claves en la memoria.
- Pantalla principal en español. Los ajustes y los menús siguen en inglés.

## Compilar

Necesitas JDK 17 o superior y el SDK de Android 37. Funciona en Android 11 o superior.

```
gradlew.bat testDebugUnitTest
gradlew.bat assembleDebug
```

## Antes de usarla

- La app envía capturas de tu pantalla al modelo que elijas (Gemini, Claude, OpenAI u otro). No la uses en apps de banco.
- Necesita el permiso de Accesibilidad, que permite leer la pantalla y tocar por ti.
- La clave del modelo se escribe en la app y queda cifrada en el teléfono.

## Licencia

[MIT](LICENSE). Se conserva el aviso de derechos del proyecto original.
