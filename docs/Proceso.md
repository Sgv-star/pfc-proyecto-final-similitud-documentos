# Informe de procesos

**Proyecto final — Fundamentos de programación funcional y concurrente**
Detección de similitud entre documentos

## Integrantes

| Nombre completo | Código |
|---|---|
| Juan Manuel Vásquez Segura | 2559961 |
| Santiago Gonzalez Villada | 2559994 |
| Manuel Alejandro Ortiz Zabala | 2559767 |
| Omar Denilson Riascos Córdoba | 2559990 |

---

Este informe muestra, para cada función recursiva del proyecto, un ejemplo
pequeño y el estado de la pila de llamados en cada paso, según el código de
`Similitud.scala` y `SimilitudPar.scala`.

Cada tabla tiene **una fila por llamada** y muestra los **argumentos con que
entra** esa llamada. La fila final, que es la que cae en el caso base, muestra
el valor que se devuelve. Los diagramas dibujan las mismas llamadas, de modo que
tabla y diagrama siempre describen lo mismo.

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
* `palabra`: la palabra en construcción, guardada **al revés** para que cada llamada solo tenga que anteponer un carácter.
* `palabras`: el vector de palabras ya cerradas, también llenado al frente.

Como la palabra se guarda invertida, hay que darle la vuelta antes de insertarla. Por la misma razón, el vector final se invierte una vez en el caso base, y así las palabras quedan en su orden original.

### Ejemplo: `normalizar("ab, c!")`

Primero se pasa todo a minúsculas; el texto queda igual. Luego arranca `recorrer("ab, c!", "", [])`.

| Llamada | `restante` | `palabra` | `palabras` | Regla que se aplica |
|---|---|---|---|---|
| 1 | `"ab, c!"` | `""` | `[]` | `a` es letra: alarga |
| 2 | `"b, c!"` | `"a"` | `[]` | `b` es letra: alarga |
| 3 | `", c!"` | `"ba"` | `[]` | `,` separador con palabra: cierra `"ab"` |
| 4 | `" c!"` | `""` | `["ab"]` | ` ` separador con palabra vacía: ignora |
| 5 | `"c!"` | `""` | `["ab"]` | `c` es letra: alarga |
| 6 | `"!"` | `"c"` | `["ab"]` | `!` separador con palabra: cierra `"c"` |
| 7 | `""` | `""` | `["c", "ab"]` | caso base: devuelve `["ab", "c"]` |

Las llamadas de entrada son siete, y la siete cae en el caso base. El paso 4 es el que evita las cadenas vacías: un separador después de otro no cierra nada. Y como las palabras se insertan al frente, el vector queda con la última palabra calculada en la primera posición; por eso se invierte al final, y la función devuelve `Vector(ab, c)`.

```mermaid
sequenceDiagram
    participant P1 as recorrer("ab, c!", "", [])
    participant P2 as recorrer("b, c!", "a", [])
    participant P3 as recorrer(", c!", "ba", [])
    participant P4 as recorrer(" c!", "", ["ab"])
    participant P5 as recorrer("c!", "", ["ab"])
    participant P6 as recorrer("!", "c", ["ab"])
    participant P7 as recorrer("", "", ["c","ab"])

    P1->>P2: letra a
    P2->>P3: letra b
    P3->>P4: coma, cierra "ab"
    P4->>P5: espacio ignorado
    P5->>P6: letra c
    P6->>P7: signo, cierra "c"
    P7-->>P1: ["c","ab"].reverse = ["ab","c"]
```

### Sobre el costo

La pila se mantiene constante, pero el tiempo de cada llamada no es constante. `palabra` y `palabras` son valores inmutables, así que `c +: palabra` y `palabra.reverse +: palabras` crean copias nuevas: sumar un carácter cuesta proporcional al largo de la palabra ya construida. Lo mismo pasa con `restante.tail`, que en `String` recorta la cadena y cuesta proporcional al texto que queda. El recorrido es correcto y no desborda la pila, pero su tiempo es cuadrático en el largo del texto, no lineal.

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

| Llamada | `restante` | `acumulador` | Regla que se aplica |
|---|---|---|---|
| 1 | `[a, b, c, d]` | `[]` | caben ventanas (4 ≥ 2): toma `[a,b]` |
| 2 | `[b, c, d]` | `[[a,b]]` | caben ventanas (3 ≥ 2): toma `[b,c]` |
| 3 | `[c, d]` | `[[b,c], [a,b]]` | caben ventanas (2 ≥ 2): toma `[c,d]` |
| 4 | `[d]` | `[[c,d], [b,c], [a,b]]` | caso base (1 < 2): devuelve `[[a,b], [b,c], [c,d]]` |

La llamada 4 es la que cae en el caso base y devuelve `acumulador.reverse`, o sea `[[a,b], [b,c], [c,d]]`, que es lo que espera la prueba de contrato.

Como el acumulador crece por el frente, el orden queda al revés y el `reverse` del caso base lo corrige. Ahí no hay inversiones de palabras, porque cada ventana sale de `take(k)` y llega en su orden natural.

```mermaid
sequenceDiagram
    participant F1 as ventanas([a,b,c,d], [])
    participant F2 as ventanas([b,c,d], [[a,b]])
    participant F3 as ventanas([c,d], [[b,c],[a,b]])
    participant F4 as ventanas([d], [[c,d],[b,c],[a,b]])

    F1->>F2: take(2) = [a,b]
    F2->>F3: take(2) = [b,c]
    F3->>F4: take(2) = [c,d]
    F4-->>F1: 1 < 2, caso base, reverse
```

### Ejemplo con el caso base en medio: `fragmentos(Vector("a","b","c"), 2)`

| Llamada | `restante` | `acumulador` | Regla que se aplica |
|---|---|---|---|
| 1 | `[a, b, c]` | `[]` | caben ventanas (3 ≥ 2): toma `[a,b]` |
| 2 | `[b, c]` | `[[a,b]]` | caben ventanas (2 ≥ 2): toma `[b,c]` |
| 3 | `[c]` | `[[b,c], [a,b]]` | caso base (1 < 2): devuelve `[[a,b], [b,c]]` |

Aquí se ve por qué el largo tiene que ser **mayor o igual** a `k` para tomar otra ventana: con `[c]` ya no alcanza.

### Sobre el costo

Igual que en `normalizar`, la pila queda constante pero cada llamada no cuesta tiempo constante: `restante.drop(1)` y `restante.take(k)` construyen vectores nuevos, así que armar las $t-k+1$ ventanas es cuadrático en la cantidad de palabras. `acumulador.reverse` sí es lineal y se hace una sola vez.

## 3. `similitudesPar`

Las funciones paralelas recursivas usan dividir y vencer. La única recursiva de la parte paralela es `similitudesPar`, que reparte el vector de parejas por la mitad y resuelve secuencialmente cuando el trozo es pequeño.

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

La llamada inicial recibe las 6 parejas, que son más que `corte = 1`, así que se parte en dos trozos de 3: `IZQ` y `DER`. Cada uno se lanza con `parallel`; mientras una corre en el hilo actual, la otra corre en el pool. Las dos hacen lo mismo: se vuelven a partir en un trozo de una pareja y otro de dos, y el de dos se parte una vez más hasta quedar en parejas sueltas.

#### Marcos activos en cada momento

| Momento | Marco que se activa | Marcos activos después | Qué pasa |
|---|---|---|---|
| 1 | `R` | `[R]` | 6 parejas; crea el reparto 3 / 3 |
| 2 | `I1` | `[R, I1]` | 3 parejas; crea el reparto 1 / 2 |
| 3 | `I2` | `[R, I1, I2]` | `[(0,1)]`; es el caso base, resuelve con `similitudes` |
| 4 | — | `[R, I1]` | `I2` devuelve `[(0,1,1.0)]` |
| 5 | `I3` | `[R, I1, I3]` | `[(0,2), (0,3)]`; crea el reparto 1 / 1 |
| 6 | `I4` | `[R, I1, I3, I4]` | `[(0,2)]`; caso base, devuelve `[(0,2,1.0)]` |
| 7 | `I5` | `[R, I1, I3, I5]` | `[(0,3)]`; caso base, devuelve `[(0,3,0.0)]` |
| 8 | — | `[R, I1]` | `I3` concatena y devuelve `[(0,2,1.0), (0,3,0.0)]` |
| 9 | — | `[R]` | `I1` concatena y devuelve `[(0,1,1.0), (0,2,1.0), (0,3,0.0)]` |
| 10 | `D1` | `[R, D1]` | 3 parejas de la derecha; crea el reparto 1 / 2 |
| 11 | `D2` | `[R, D1, D2]` | `[(1,2)]`; caso base, devuelve `[(1,2,1.0)]` |
| 12 | `D3` | `[R, D1, D3]` | `[(1,3), (2,3)]`; crea el reparto 1 / 1 |
| 13 | `D4` | `[R, D1, D3, D4]` | `[(1,3)]`; caso base, devuelve `[(1,3,0.0)]` |
| 14 | `D5` | `[R, D1, D3, D5]` | `[(2,3)]`; caso base, devuelve `[(2,3,0.0)]` |
| 15 | — | `[R, D1]` | `D3` concatena y devuelve `[(1,3,0.0), (2,3,0.0)]` |
| 16 | — | `[R]` | `D1` concatena y devuelve `[(1,2,1.0), (1,3,0.0), (2,3,0.0)]` |
| 17 | — | `[]` | `R` concatena las seis mediciones y devuelve el resultado |

El marco más profundo alcanza **cuatro** marcos: `[R, I1, I3, I4]` en la izquierda y `[R, D1, D3, D4]` en la derecha. Son cuatro marcos porque hubo **tres particiones** en el camino: `6 → 3 → 2 → 1`.

```mermaid
sequenceDiagram
    participant R as R: 6 parejas
    participant I1 as I1: 3 parejas
    participant I3 as I3: (0,2),(0,3)
    participant I4 as I4: (0,2)
    participant I5 as I5: (0,3)

    R->>R: parte 6 en 3 y 3
    R->>I1: paralelo izquierda
    I1->>I1: parte 3 en 1 y 2
    I1->>I4: (0,1) va directo a similitudes
    I1->>I3: paralelo derecha, 2 parejas
    I3->>I4: paralelo izquierda
    I4-->>I3: [(0,2,1.0)]
    I3->>I5: paralelo derecha
    I5-->>I3: [(0,3,0.0)]
    I3-->>I1: izq ++ der = [(0,2,1.0),(0,3,0.0)]
    I1-->>R: izq ++ der = [(0,1,1.0),(0,2,1.0),(0,3,0.0)]
    Note over R: la derecha se despliega igual con D1, D3, D4 y D5
    R-->>R: izq ++ der con las seis mediciones
```

#### Cómo se va desplegando

La concatenación **no ocurre una sola vez al final**: ocurre en cada marco, al volver, y cada nivel une solo sus dos mitades. Leído de abajo hacia arriba sobre el camino de la izquierda:

```text
I4 devuelve [(0,2,1.0)]
I5 devuelve [(0,3,0.0)]
I3 devuelve [(0,2,1.0)] ++ [(0,3,0.0)]              = [(0,2,1.0), (0,3,0.0)]
I2 devuelve [(0,1,1.0)]
I1 devuelve [(0,1,1.0)] ++ [(0,2,1.0), (0,3,0.0)]   = [(0,1,1.0), (0,2,1.0), (0,3,0.0)]
```

Y en el marco raíz se juntan las dos ramas:

```text
R devuelve izq ++ der = [(0,1,1.0), (0,2,1.0), (0,3,0.0), (1,2,1.0), (1,3,0.0), (2,3,0.0)]
```

Ese resultado es idéntico al de `similitudes`, en el mismo orden de `ps`. Con `corte = 0` o negativo pasa lo mismo, porque la condición usa `Math.max(corte, 1)`: nunca se crea una tarea para una pareja sola.

Una precisión sobre la pila: la profundidad es logarítmica en la cantidad de parejas (aquí, cuatro marcos), pero las ramas no están todas activas al mismo tiempo. La tabla describe el recorrido en orden, primero la izquierda completa y después la derecha; las dos tareas creadas con `parallel` sí llegan a estar vivas a la vez, repartidas entre el hilo actual y el pool. El caso base acota la recursión: con `ps.length <= corte` se deja el trabajo en la versión secuencial y no se crean más tareas.

### `detectarDirectoPar` (encadena el paralelismo)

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

### `detectarConIndicePar` (tres etapas paralelas)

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

El `indiceInvertidoPar` tiene su propio proceso de dos tareas. La mitad derecha se indexa en cero, así que sus posiciones quedan desplazadas, y es **la propia tarea derecha** la que las desplaza: el `.map` está dentro del segundo argumento de `parallel`, no después.

```scala
val (izq, der) = parallel(
  indiceInvertido(hs.take(mitad)),
  indiceInvertido(hs.drop(mitad)).map(e => (e._1, e._2.map(i => i + mitad))))
fusionar(izq, der)
```

```mermaid
sequenceDiagram
    participant M as indiceInvertidoPar(hs)
    participant I as tarea izquierda
    participant D as tarea derecha

    M->>I: indiceInvertido(hs.take(mitad))
    M->>D: indiceInvertido(hs.drop(mitad))
    D->>D: desplaza sus propias posiciones con i + mitad
    I-->>M: índice izquierdo, ya sin desplazamiento
    D-->>M: índice derecho, ya desplazado
    M->>M: fusionar(izq, der)
```

Por eso el desplazamiento no aparece en el hilo que coordina: es trabajo de la tarea derecha, y se hace antes de que su resultado salga de la tarea.

## 4. Funciones de alto orden

La rúbrica pide explicar **el enfoque** de funciones de alto orden y el proceso que sigue la solución. Este es el punto donde se ve: en casi todo el proyecto la iteración no se escribe a mano, sino que se le entrega a una función que recibe otra función como argumento. Por eso la solución no tiene ni un `while`, y las únicas recursiones son `normalizar`, `fragmentos` y `similitudesPar`.

El patrón es siempre el mismo: se declara **qué** transformar, y la biblioteca decide **cómo** recorrer. Los tres casos que más se usan:

| Función de alto orden | Recibe | Dónde aparece | Qué se logra |
|---|---|---|---|
| `map` | una función elemento → elemento | `huellas`, `similitudes` | una huella por documento, una medición por pareja |
| `flatMap` | una función elemento → colección | `parejas`, `indiceInvertido`, `parejasCandidatas` | aplanar la lista de listas |
| `filter` | un predicado | `ranking`, `parejasCandidatas` | quedarse con lo que cumple |
| `foldLeft` | un valor inicial y una función (acumulado, elemento) → acumulado | `fusionar` | reducir una colección a un único valor |
| `groupBy` y `sortBy` | un criterio calculado | `indiceInvertido`, `ranking` | agrupar y ordenar sin escribir el algoritmo |

### Trazado de `fusionar` con `foldLeft`

```scala
def fusionar(i1: Indice, i2: Indice): Indice =
  i2.foldLeft(i1) { (acc, entrada) =>
    acc.updated(entrada._1, acc.getOrElse(entrada._1, Set.empty[Int]) ++ entrada._2)
  }
```

La función que recibe `foldLeft` es la lambda `(acc, entrada) => …`. `foldLeft` la aplica una vez por entrada de `i2`, y el `acc` de un paso es el resultado del anterior. Con `i1 = [[a,b] → {0}, [c,d] → {1}]` e `i2 = [[a,b] → {2}, [e,f] → {2}]`:

| Paso | `acc` al entrar | `entrada` | Cálculo | `acc` al salir |
|---|---|---|---|---|
| 1 | `[[a,b] → {0}, [c,d] → {1}]` | `[a,b] → {2}` | `{0} ++ {2}` | `[[a,b] → {0,2}, [c,d] → {1}]` |
| 2 | `[[a,b] → {0,2}, [c,d] → {1}]` | `[e,f] → {2}` | no está: `∅ ++ {2}` | `[[a,b] → {0,2}, [c,d] → {1}, [e,f] → {2}]` |

El paso 1 es el interesante: el fragmento está en los dos índices, y la lambda usa `getOrElse` para no perder el conjunto que ya tenía. Sin ese `getOrElse`, la segunda mitad pisaría a la primera y el índice quedaría mal. El paso 2 es el caso nuevo, donde `getOrElse` entrega el conjunto vacío y basta con agregar la entrada.

### Trazado de `ranking` con `filter`, `sortBy` y `take`

```scala
val queAlcanzan = ss.filter(m => m._3 >= umbral)
val ordenadas = queAlcanzan.sortBy(m => (-m._3, m._1, m._2))
if (p <= 0) Vector() else ordenadas.take(p)
```

Aquí se encadenan tres funciones de alto orden, y cada una recibe una función distinta. Con `ss = [(0,1,0.2), (0,2,0.9), (1,2,0.9), (0,3,0.4), (1,3,0.2)]`, `umbral = 0.4` y `p = 2`:

| Etapa | Función que recibe | Qué pasa | Resultado |
|---|---|---|---|
| `filter` | `m => m._3 >= umbral` | descarta 0.2 y 0.2 | `[(0,2,0.9), (1,2,0.9), (0,3,0.4)]` |
| `sortBy` | `m => (-m._3, m._1, m._2)` | ordena por similitud descendente y desempata por `i` y `j` | `[(0,2,0.9), (1,2,0.9), (0,3,0.4)]` |
| `take` | — | se queda con las 2 primeras | `[(0,2,0.9), (1,2,0.9)]` |

Lo importante ocurre en `sortBy`: la lambda no devuelve el elemento sino la **clave** por la que se compara, una tupla con el negativo de la similitud. Negar la similitud convierte un orden ascendente (el único que da `sortBy`) en el descendente que se necesita, sin escribir ningún comparador. Los otros dos campos deciden los empates por posición y no por orden de llegada.

### Qué se gana con este enfoque

Cada etapa se puede leer y probar por separado: `filter` elige, `sortBy` ordena, `take` recorta. Cambiar el criterio de desempate es cambiar una tupla, no reescribir un ciclo. Y como las colecciones son inmutables, ninguna de estas funciones modifica su entrada: cada una devuelve una colección nueva.

## 5. Expresión `for ... yield` y su traducción

El enunciado permite usar `for` con `yield`, y aquí se aprovechó para escribir los dos recorridos anidados que aparecen en el código: uno en `parejas` y otro en `indiceInvertido`. Vale la pena dejar explícito en qué se traducen, porque la explicación del anidamiento queda escondida detrás de la azúcar sintáctica.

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

Conviene ser preciso con lo que la recursión de cola garantiza: ahorra **espacio** en la pila, no tiempo. En `normalizar` y `fragmentos` el recorrido no desborda la pila, pero cada llamada construye valores inmutables nuevos, así que el costo total sigue creciendo de forma cuadrática.
