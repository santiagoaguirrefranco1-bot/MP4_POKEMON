# MP4_POKEMON (Pokemon TCG Pocket - MP4)

Proyecto MP4 (Java SE, MVC) basado en el MP3 de Pokemon TCG Pocket.

## Integrantes
- COMPLETAR: Nombre integrante 1
- COMPLETAR: Nombre integrante 2
- COMPLETAR: Nombre integrante 3

> Nota: actualicen esta sección con los nombres reales del equipo antes de la entrega final.

## Estructura (MVC)
- `src/Modelo/`: lógica del juego, reglas, entidades y persistencia.
- `src/Vista/`: consola y GUI (sin lógica de reglas ni I/O de archivos).
- `src/Controlador/`: coordina vista/modelo y maneja excepciones para mostrar mensajes.
- `src/App.java`: punto de entrada.

## Requisitos implementados

### RF1 - Persistencia (archivos de texto)
Se implementó persistencia en texto plano (`.txt`) usando `java.nio` en `Modelo.Persistencia.GestorPersistencia`.

- Guardar/Cargar mazo de cartas (`FORMATO=MAZO_TCG_V1`).
- Guardar/Cargar partida en curso (`FORMATO=PARTIDA_TCG_V1`).
- Slots de partida (4): `ejemplos/partida_slot_1.txt` ... `ejemplos/partida_slot_4.txt`.
- Se puede cargar desde ruta manual y eliminar slots desde la UI (con confirmación).
- El guardado de partida incluye estado suficiente para reanudar: turno, jugador actual, turno en curso, turnos jugados, pendiente de activo por KO, ganador/motivo, mano/mazo/descarte/activo/banca/premios/energía de zona/estado de energía y soporte, y estado de cada Pokémon (PS actual, energías, listo para evolucionar y cadena de evolución).

### RF2 - Manejo de errores y excepciones personalizadas
No se usan `catch (Exception)` genéricos ni capturas vacías en `src/`.

Excepciones personalizadas:
- `Modelo.Excepciones.MazoInvalidoException`: mazo inválido (tamaño/cantidad de copias/básicos insuficientes).
- `Modelo.Excepciones.ArchivoNoEncontradoException`: archivo inexistente al cargar.
- `Modelo.Excepciones.ArchivoCorruptoException`: formato inválido/corrupto o datos inconsistentes.
- `Modelo.Excepciones.PersistenciaException`: errores de I/O o ruta inválida (base de persistencia).
- `Modelo.Excepciones.CartaDesconocidaException`: nombre de carta no reconocido por la fábrica.
- `Modelo.Excepciones.AccionNoPermitidaException`: acción inválida según reglas del juego.

Dónde se lanzan/capturan (ejemplos):
- Se lanzan en modelo/persistencia (`Mazo.validar()`, `GestorPersistencia`, `Partida`/flujo de preparación y acciones).
- Se capturan en `Controlador.ControladorJuego` para mostrar mensajes claros en la vista y evitar cierres inesperados.

### RF3 - Estructuras de datos (uso justificado)

| Estructura | Dónde se usa | Por qué |
|---|---|---|
| `ArrayDeque` / `Deque` | `Mazo.cartas` (robo), `Jugador.descarte` (pila), `ClasePokemon.cadenaPrevia` (pila evolución), `Partida.ordenTurnos` (cola) | Permite operaciones eficientes en extremos (`pollFirst/push/peek`) para modelar pila/cola naturalmente. |
| `HashMap` / `Map` | `Partida.turnosJugados`, `Mazo.validar()` (conteo de copias por nombre) | Búsqueda/actualización por clave en O(1) promedio (jugador/carta -> contador). |
| `LinkedHashSet` / `Set` | `Mazo.tiposPokemon`, `GestorPersistencia.NOMBRES_CARTAS_VALIDAS` | Evita duplicados y permite validación rápida; en mazo conserva orden de aparición de tipos. |
| `ArrayList` / `List` | Mano, banca, ataques, listas de opciones y parsing | Colección dinámica simple para orden/indexado y recorrido. |

## Formato de archivos

### Mazo (`FORMATO=MAZO_TCG_V1`)
```txt
FORMATO=MAZO_TCG_V1
NOMBRE=Mazo Fuego y Rayo
CARTAS
Charmander
Charmander
...
```
- Una carta por línea después de `CARTAS`.
- El mazo se valida al cargar (20 cartas, máx. 2 copias por nombre, mín. 6 Pokémon básicos).

### Partida (`FORMATO=PARTIDA_TCG_V1`)
Archivo de texto con claves `CLAVE=VALOR` y bloques `[JUGADOR] ... [/JUGADOR]`.
Incluye estado global (turno, índice actual, turno en curso, turnos jugados, pendiente activo, ganador/motivo) y por jugador:
- nombre, puntos premio, zona energía, flags de turno
- activo, banco, mano, descarte, mazo

Serialización de Pokémon:
- `NOMBRE;PS_ACTUAL;LISTO_EVOLUCION;ENERGIA1:ENERGIA2:...`
- Si hay cadena de evolución, se guarda como niveles separados por `|` (actual|previa|...).

## Ejemplos incluidos
- `ejemplos/mazo_fuego_rayo.txt`
- `ejemplos/mazo_agua.txt`
- `ejemplos/partida_slot_1.txt` (partida guardada de ejemplo / slot 1)

## Compilación y ejecución

### Consola
```bash
javac -d bin $(find src -name "*.java")
java -cp bin App consola
```

### GUI
```bash
javac -d bin $(find src -name "*.java")
java -cp bin App gui
```

En Windows (PowerShell), compilar con:
```powershell
$files = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName }
javac -d bin $files
java -cp bin App consola
```

## Notas
- Las vistas no realizan lectura/escritura de archivos; solo piden rutas/opciones y muestran mensajes.
- La persistencia usa `java.nio.file.Files`/`Path` (Java SE).
