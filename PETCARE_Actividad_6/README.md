# PETCARE – Actividad 6
Implementación académica de un MVP web con Java 17 y programación orientada a objetos.

## Requisitos
- JDK 17 o superior.
- Navegador web actualizado.

## Descarga
```bash
git clone https://github.com/Stivensho/-PETCARE.git
cd ./-PETCARE/PETCARE_Actividad_6
```
Todos los comandos se ejecutan dentro de la carpeta `PETCARE_Actividad_6` (donde están `src`, `test` y `web`).

## Pruebas automatizadas
```bash
javac --add-modules jdk.httpserver -d out src/petcare/*.java test/petcare/*.java
java --add-modules jdk.httpserver -cp out petcare.PetcareServiceTest
```

## Ejecución
Desde la carpeta raíz del proyecto:

```bash
javac --add-modules jdk.httpserver -d out src/petcare/*.java
java --add-modules jdk.httpserver -cp out petcare.PetcareApplication
```

Abrir http://localhost:8080

Para usar otro puerto:
`java --add-modules jdk.httpserver -cp out petcare.PetcareApplication 8090`

## Funciones disponibles
- Consulta y búsqueda de proveedores activos por tipo de servicio y zona/nombre.
- Registro de solicitudes con nombre del propietario, mascota, fecha y franja.
- Estado inicial Pendiente.
- Respuesta del proveedor: Aceptar o Rechazar.
- Consulta de solicitudes del propietario.
- Gestión administrativa: aprobar, suspender y reactivar proveedores.

## Estructura
- `src/petcare`: clases de dominio, repositorio, servicio y servidor HTTP.
- `test/petcare`: pruebas automatizadas.
- `web`: interfaz HTML, estilos CSS y JavaScript.

## Alcance y limitaciones
Los datos se almacenan en memoria y se reinician al detener el servidor. No hay autenticación real, base de datos, pagos, geolocalización ni notificaciones externas. Los perfiles y datos son demostrativos. El cambio de vista representa los roles para fines académicos; no es un control de acceso seguro para producción.
