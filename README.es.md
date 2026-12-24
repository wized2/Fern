<p align="center">
  <img src="assets/home-dark.png" width="230" alt="Pantalla de inicio de Fern, tema oscuro"/>
</p>

<h1 align="center">Fern</h1>

<p align="center"><a href="README.md">English</a> · Español</p>

<p align="center">
  <b>El pulso en vivo de tu Android.</b><br/>
  CPU, RAM, batería, almacenamiento y red en una app Material You tranquila.<br/>
  Sin conexión · Sin anuncios · Sin rastreadores · Shizuku / root opcional
</p>

## Qué hace

**Monitor**
- **Panel en vivo:** CPU, RAM, batería, almacenamiento y red de un vistazo
- **Tendencias:** gráficos que puedes recorrer con el dedo, comparación con el periodo anterior y exportación a CSV
- **Detalles al tocar:** lecturas técnicas de cada tarjeta y un botón para copiar el resumen
- **Hardware:** procesador, memoria, pantalla, cámaras, sistema operativo y conectividad
- **Apps instaladas:** búsqueda, filtros, ficha de cada app y exportación de la lista
- **Sensores y pruebas:** gráfico en vivo de cada sensor y pruebas de hardware

**Comodidad**
- **Avisos claros** en lenguaje sencillo y recordatorio de carga al 80 / 90 / 95 %
- **Material You:** colores a tu gusto, tema claro, oscuro o del sistema
- **Widgets** de batería, RAM, almacenamiento y resumen
- **Ventana flotante** opcional con temperatura y RAM
- **Idiomas:** inglés, español, alemán, francés, portugués de Brasil, árabe y turco. Las pantallas aún sin traducir aparecen en inglés

**Privacidad**
- Sin cuenta, sin analíticas, sin anuncios. Fern no tiene permiso de Internet: nada sale de tu teléfono

## Instalación

| Origen | Cómo |
|---|---|
| **GitHub** | Descarga `Fern-release.apk` de la [última versión](https://github.com/wized2/Fern/releases/latest) |
| **Obtainium** | Añade `https://github.com/wized2/Fern` como fuente |
| **F-Droid** | Enviada al repositorio oficial, pendiente de revisión |

Necesitas **Android 8.0 (API 26)** o posterior.

### Verificar la firma

El certificado de firma de todas las versiones tiene esta huella SHA-256:

```text
a97be3e0460cdae458250b8261d62b5abf79a06e4a6d9fe6d94b04daff513ed2
```

## Compilar desde el código

Necesitas JDK 17 y el SDK de Android (compile SDK 35).

```bash
git clone https://github.com/wized2/Fern.git
cd Fern
./gradlew assembleStableDebug
./gradlew testStableDebugUnitTest
```

## Contribuir

Las contribuciones son bienvenidas. Lee [CONTRIBUTING.md](CONTRIBUTING.md) (en inglés), crea tu rama desde **`beta`** y abre el pull request contra **`beta`**. Las ideas y comentarios van en [Discussions](https://github.com/wized2/Fern/discussions).

## Licencia

[MIT](LICENSE) · Project Endroid
