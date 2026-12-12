# Informe de procesos

Este informe muestra, para cada función recursiva del proyecto, un ejemplo
pequeño y el estado de la pila de llamados en cada paso, según el código de
`Similitud.scala` y `SimilitudPar.scala`.

Un detalle que vale para todo el documento: la recursión **de cola** no deja
llamados pendientes. Cada paso reemplaza el estado del anterior en lugar de
apilarlo, así que la "pila" que se dibuja es una secuencia de estados, no una
torre que crece. En los diagramas de `mermaid` se marca la llamada inicial, los
pasos de la recursión y, al final, el valor que devuelve el caso base.

## 1. `normalizar`

Pasa el texto a minúsculas y devuelve sus palabras, conservando solo letras y
dígitos. Cualquier otro carácter separa palabras y no quedan cadenas vacías.

```scala
def normalizar(texto: String): Vector[String] = {
  val minusculas = texto.toLowerCase()

  @annotation.tailrec
  def recorrer(restante: String, palabra: String, palabras: Vector[String]): Vector[String] =
    if (restante.isEmpty) {
      if (palabra.isEmpty) palabras.reverse
      else (palabra.reverse +: palabras).reverse
    }
    else {
      val c = restante.head
      if (c.isLetterOrDigit) recorrer(restante.tail, c +: palabra, palabras)
      else if (palabra.isEmpty) recorrer(restante.tail, "", palabras)
      else recorrer(restante.tail, "", palabra.reverse +: palabras)
    }

  recorrer(minusculas, "", Vector())
}
```

La función interna `recorrer` tiene tres parámetros:

* `restante`: el texto que falta por procesar. En cada paso pierde su primer carácter.
* `palabra`: la palabra en construcción, guardada **al revés** para que agregar un carácter al frente cueste $O(1)$.
* `palabras`: el vector de palabras ya cerradas, también llenado al frente.

Como la palabra se guarda invertida, hay que darle la vuelta antes de insertarla. Por la misma razón, el vector final se invierte una vez en el caso base, y así las palabras quedan en su orden original.

### Ejemplo: `normalizar("ab, c!")`

Primero se pasa todo a minúsculas; el texto queda igual. Luego arranca `recorrer("ab, c!", "", [])`.

| Paso | `restante` | `c` | Regla que se aplica | `palabra` | `palabras` |
|---|---|---|---|---|---|
| 0 | `"ab, c!"` | — | llamada inicial | `""` | `[]` |
| 1 | `"ab, c!"` | `a` | letra: alarga | `"a"` | `[]` |
| 2 | `"b, c!"` | `b` | letra: alarga | `"ba"` | `[]` |
| 3 | `", c!"` | `,` | separador con palabra: cierra | `""` | `["ab"]` |
| 4 | `" c!"` | ` ` | separador con palabra vacía: ignora | `""` | `["ab"]` |
| 5 | `"c!"` | `c` | letra: alarga | `"c"` | `["ab"]` |
| 6 | `"!"` | `!` | separador con palabra: cierra | `""` | `["c", "ab"]` |
| 7 | `""` | — | caso base | `""` | `["c", "ab"]` |

En el caso base la palabra está vacía, así que el resultado es `palabras.reverse`, es decir `["ab", "c"]`. La función devuelve `Vector(ab, c)`, que coincide con el valor esperado.

Nótense dos cosas. El paso 4 es el que evita las cadenas vacías: un separador después de otro no cierra nada. Y como las palabras se insertan al frente, el vector queda con la última palabra calculada en la primera posición; por eso se invierte al final.

```mermaid
sequenceDiagram
    participant P0 as recorrer("ab, c!", "", [])
    participant P1 as recorrer("b, c!", "a", [])
    participant P2 as recorrer(", c!", "ba", [])
    participant P3 as recorrer(" c!", "", ["ab"])
    participant P4 as recorrer("c!", "", ["ab"])
    participant P5 as recorrer("!", "c", ["ab"])
    participant P6 as recorrer("", "", ["c","ab"])

    P0->>P1: letra a
    P1->>P2: letra b
    P2->>P3: coma, cierra "ab"
    P3->>P4: espacio ignorado
    P4->>P5: letra c
    P5->>P6: signo, cierra "c"
    P6-->>P0: ["c","ab"].reverse = ["ab","c"]
```

## 2. `fragmentos`

Devuelve las $t-k+1$ ventanas de $k$ palabras consecutivas, y el vector vacío si hay menos de $k$ palabras.

```scala
def fragmentos(ts: Vector[String], k: Int): Vector[Fragmento] = {

  @annotation.tailrec
  def ventanas(restante: Vector[String], acumulador: Vector[Fragmento]): Vector[Fragmento] =
    if (k <= 0 || restante.length < k) acumulador.reverse
    else ventanas(restante.drop(1), restante.take(k) +: acumulador)

  ventanas(ts, Vector())
}
```

* `restante`: las palabras que aún no se han recortado. Cada paso bota la primera.
* `acumulador`: los fragmentos ya formados, agregados al frente.

El caso base es `restante.length < k`: ya no caben más ventanas. La condición `k <= 0` es una protección para que la función no entre en un ciclo infinito si recibe un `k` no válido.

### Ejemplo: `fragmentos(Vector("a","b","c","d"), 2)`

| Paso | `restante` | ¿Cabe otra ventana? | `restante.take(2)` | `acumulador` |
|---|---|---|---|---|
| 0 | `[a, b, c, d]` | sí (4 ≥ 2) | `[a, b]` | `[[a,b]]` |
| 1 | `[b, c, d]` | sí (3 ≥ 2) | `[b, c]` | `[[b,c], [a,b]]` |
| 2 | `[c, d]` | sí (2 ≥ 2) | `[c, d]` | `[[c,d], [b,c], [a,b]]` |
| 3 | `[d]` | no (1 < 2) | — | `[[c,d], [b,c], [a,b]]` |

En el paso 3 el caso base devuelve `acumulador.reverse`, o sea `[[a,b], [b,c], [c,d]]`, que es lo que espera la prueba de contrato.

Como el acumulador crece por el frente, el orden queda al revés y el `reverse` del caso base lo corrige. Ahí no hay inversiones de palabras, porque cada ventana sale de `take(k)` y llega en su orden natural.

```mermaid
sequenceDiagram
    participant F0 as ventanas([a,b,c,d], [])
    participant F1 as ventanas([b,c,d], [[a,b]])
    participant F2 as ventanas([c,d], [[b,c],[a,b]])
    participant F3 as ventanas([d], [[c,d],[b,c],[a,b]])

    F0->>F1: take(2) = [a,b]
    F1->>F2: take(2) = [b,c]
    F2->>F3: take(2) = [c,d]
    F3-->>F0: 1 < 2, caso base, reverse
```

### Ejemplo con el caso base en medio: `fragmentos(Vector("a","b","c"), 2)`

| Paso | `restante` | `take(2)` | `acumulador` |
|---|---|---|---|
| 0 | `[a, b, c]` | `[a, b]` | `[[a,b]]` |
| 1 | `[b, c]` | `[b, c]` | `[[b,c], [a,b]]` |
| 2 | `[c]` | — | caso base |

Aquí se ve por qué el largo tiene que ser **mayor o igual** a `k` para tomar otra ventana: con `[c]` ya no alcanza.

## 3. `similitudesPar`

Las funciones paralelas recursivas usan dividir y vencer. La única recursiva hoy es `similitudesPar`, que reparte el vector de parejas por la mitad y resuelve secuencialmente cuando el trozo es pequeño.

```scala
def similitudesPar(hs: Vector[Huella], ps: Vector[Pareja],
                   corte: Int): Vector[Medicion] =
  if (ps.length <= Math.max(corte, 1)) similitudes(hs, ps)
  else {
    val mitad = ps.length / 2
    val (izq, der) = parallel(
      similitudesPar(hs, ps.take(mitad), corte),
      similitudesPar(hs, ps.drop(mitad), corte))
    izq ++ der
  }
```

Esta **no** es de cola: las dos ramas se lanzan con `parallel` y el resultado de cada una se necesita después para concatenar. La pila sí crece, pero solo $O(\log p)$ niveles, donde $p$ es la cantidad de parejas, porque el vector se parte en mitades.

### Ejemplo: `similitudesPar(hs, parejas(4), 1)`

Con 4 documentos hay $\binom{4}{2} = 6$ parejas, y `parejas(4)` devuelve `[(0,1), (0,2), (0,3), (1,2), (1,3), (2,3)]`. Con `corte = 1`, cualquier trozo de más de una pareja se vuelve a partir.

La llamada inicial recibe las 6 parejas, que son más que `corte = 1`, así que se parte en dos trozos de 3: `IZQ` y `DER`. Cada uno se lanza como tarea con `parallel`; mientras una corre en el hilo actual, la otra corre en el pool.

* **`IZQ`** tiene 3 parejas, todavía más que el corte, así que se vuelve a partir en `A = [(0,1)]` y `B = [(0,2), (0,3)]`. El trozo `A` cae en el caso base (`1 <= 1`) y se resuelve con `similitudes`. El trozo `B` se parte otra vez en `[(0,2)]` y `[(0,3)]`, y las dos llegan al caso base.
* **`DER`** se comporta igual: se parte en `[(1,2)]` y `[(1,3), (2,3)]`, y baja hasta parejas individuales.
* Al final cada trozo devuelve sus mediciones y se concatenan con `izq ++ der` en el camino de vuelta.

```mermaid
graph TD
    R["similitudesPar: 6 parejas"] --> IZQ["tarea IZQ: 3 parejas"]
    R --> DER["tarea DER: 3 parejas"]
    IZQ --> A["(0,1): 1 pareja, corte, similitudes"]
    IZQ --> B["(0,2),(0,3): 2 parejas"]
    B --> B1["(0,2): corte"]
    B --> B2["(0,3): corte"]
    DER --> F["(1,2): 1 pareja, corte, similitudes"]
    DER --> G["(1,3),(2,3): 2 parejas"]
    G --> G1["(1,3): corte"]
    G --> G2["(2,3): corte"]
    A --> J["izq ++ der"]
    B1 --> J
    B2 --> J
    F --> J
    G1 --> J
    G2 --> J
```

En la pila real esto son tres niveles: `R` esperando a `IZQ` y `DER`, cada uno esperando a sus hijos, y los hijos resolviendo en `similitudes`. Con `corte = 0` o negativo pasa lo mismo, porque la condición usa `Math.max(corte, 1)`: nunca se crea una tarea para una pareja sola.

Cada rama produce sus mediciones en el orden de `ps` y la concatenación `izq ++ der` respeta ese orden, por eso el resultado es idéntico al de `similitudes`. El caso base acota la recursión: con `ps.length <= corte` se deja el trabajo en la versión secuencial y no se crean más tareas.

## 3.1 `detectarDirectoPar` (encadena el paralelismo)

Esta solución sí es una composición de funciones, pero el proceso que genera importa porque cada etapa ya paraleliza por su cuenta:

```scala
def detectarDirectoPar(c: Corpus, k: Int, umbral: Double, p: Int, corte: Int): Vector[Medicion] = {
  val hs = huellasPar(c, k)
  val ps = parejas(c.length)
  ranking(similitudesPar(hs, ps, corte), umbral, p)
}
```

El árbol de tareas en este caso es una cadena de tres etapas, donde solo la segunda se subdivide:

```mermaid
graph LR
    A["huellasPar: parallel sobre 2 mitades del corpus"] --> B["parejas: n(n-1)/2, secuencial"]
    B --> C["similitudesPar: 2 tareas y luego cortes"]
    C --> D["ranking: secuencial"]
```

## 3.2 `detectarConIndicePar` (tres etapas paralelas)

```scala
def detectarConIndicePar(c: Corpus, k: Int, umbral: Double, p: Int, corte: Int): Vector[Medicion] = {
  val hs = huellasPar(c, k)
  val idx = indiceInvertidoPar(hs)
  val ps = parejasCandidatas(idx)
  ranking(similitudesPar(hs, ps, corte), umbral, p)
}
```

Aquí hay **dos** puntos de paralelismo antes de la última etapa: `huellasPar` e `indiceInvertidoPar`, que a su vez usa `parallel` sobre las dos mitades.

```mermaid
graph LR
    A["huellasPar"] --> B["indiceInvertidoPar: parallel sobre 2 mitades y fusionar"]
    B --> C["parejasCandidatas: secuencial"]
    C --> D["similitudesPar: 2 tareas y luego cortes"]
    D --> E["ranking: secuencial"]
```

El `indiceInvertidoPar` tiene su propio proceso de dos tareas, en el que la mitad derecha se indexa en cero y luego se desplazan sus posiciones:

```mermaid
sequenceDiagram
    participant M as indiceInvertidoPar(hs)
    participant I as tarea izquierda
    participant D as tarea derecha

    M->>I: indiceInvertido(hs.take(mitad))
    M->>D: indiceInvertido(hs.drop(mitad))
    D-->>M: índice con posiciones desde 0
    M->>M: desplaza cada posición con i + mitad
    I-->>M: índice izquierdo
    M-->>M: fusionar(izq, der)
```

## 4. Funciones sin recursión propia

Algunas funciones recorren colecciones con `map` y filtros, pero no generan llamados recursivos propios; se describen en `Correccion.md`. Para completar el panorama:

* `huella` aplica `fragmentos` y convierte el resultado en un `Set`.
* `huellas` recorre el corpus con `map` y llama a `huella` una vez por documento.
* `huellasPar` aplica `parallel` sobre las dos mitades del corpus; el paralelismo lo aporta `parallel`, no una recursión escrita por nosotros.
* `fusionar` recorre un índice con `foldLeft`; no es recursiva de cola escrita por nosotros, pero tampoco crea tareas.
* `parejasCandidatas`, `ranking` y `similitudes` trabajan con `flatMap`, `filter`, `sortBy` y `map` sobre colecciones.

## 5. Expresión `for ... yield` y su traducción

El enunciado pide explicar en qué operaciones se traduce cada `for` con `yield` que se haya usado. En el código hay dos: uno en `parejas` y otro en `indiceInvertido`.

### `parejas`

```scala
def parejas(n: Int): Vector[Pareja] =
  for {
    i <- Vector.range(0, n)
    j <- Vector.range(i + 1, n)
  } yield (i, j)
```

Un `for` con dos generadores se traduce a un `flatMap` del primero con un `map` del segundo:

```scala
Vector.range(0, n).flatMap(i => Vector.range(i + 1, n).map(j => (i, j)))
```

La diferencia entre `range(0, n)` y `range(i + 1, n)` es la que garantiza `i < j` y evita las parejas repetidas.

### `indiceInvertido`

```scala
val entradas = for {
  i <- Vector.range(0, hs.length)
  f <- hs(i)
} yield (f, i)
```

Se traduce igual, con `flatMap` en `i` y `map` en `f`:

```scala
Vector.range(0, hs.length).flatMap(i => hs(i).map(f => (f, i)))
```

El resultado es la lista de pares fragmento-posición, uno por cada aparición de cada fragmento. Después, `groupBy` junta las entradas del mismo fragmento y el `toSet` convierte las posiciones en un conjunto.

## 6. Por qué la recursión de cola importa aquí

En `normalizar` y `fragmentos` la llamada recursiva es lo último que se ejecuta, así que `@annotation.tailrec` permite al compilador reemplazar la recursión por un bucle. La pila se mantiene constante aunque el texto tenga miles de palabras.

En `similitudesPar` no puede ser de cola, porque cada llamada espera los resultados de sus dos mitades para concatenarlos. La mitigación no es la cola, sino la partición en mitades: la profundidad es logarítmica y el caso base `corte` corta la recursión antes de llegar a parejas sueltas.

## 7. Estado del proyecto con este informe

Al cerrar el proyecto, las 18 funciones del enunciado están implementadas y las 107 pruebas están en verde: 72 en `SimilitudTest` y 35 en `SimilitudParTest`. Cada función tiene sus 5 casos propios, además de las pruebas de contrato.

Las únicas funciones con recursión escrita por nosotros son `normalizar` y `fragmentos` (de cola) y `similitudesPar` (dividir y vencer). Las demás paralelas, `huellasPar` e `indiceInvertidoPar`, delegan el paralelismo en `parallel` del paquete `common` y se explican como cadenas de tareas en las secciones 3.1, 3.2 y 4.

Conviene revisar este informe si más adelante se cambia la forma de alguna función, sobre todo si se reescribe `similitudesPar` de manera iterativa o si se resuelven las etapas de `detectarConIndicePar` con otra estrategia de paralelismo.
