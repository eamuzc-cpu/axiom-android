# AXIOM para Android

Asistente que maneja tu teléfono con pedidos de voz o de texto: lee la pantalla, toca, escribe y cambia de app.
La pantalla principal es un orbe que reacciona cuando hablas, con un chat minimalista abajo.

Es un derivado de [OpenPhoneUse](https://github.com/joungminsung/OpenPhoneUse), de joungminsung (MIT). La base técnica
es de ese proyecto; su documentación original está en [`README.openphoneuse.md`](README.openphoneuse.md).

> Versión 0.1, en pruebas. Está instalada en un teléfono real, pero todavía no se midió qué tan bien completa tareas.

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

La versión para Windows está en el repositorio [`axiom`](https://github.com/eamuzc-cpu/axiom).

## Licencia

[MIT](LICENSE). Se conserva el aviso de derechos del proyecto original.
