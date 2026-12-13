# Informe de corrección

**Proyecto final — Fundamentos de programación funcional y concurrente**
**Detección de similitud entre documentos**

## Integrantes

- Juan Manuel Vásquez Segura — código: 2559961
- Santiago Gonzalez Villada — código: 2559994
- Manuel Alejandro Ortiz Zabala — código: 2559767
- Omar Denilson Riascos Córdoba — código: 2559990

---

## 1. Convenciones y técnica de argumentación

**Notación.**

- Un vector se escribe $\langle a_1,\ldots,a_n\rangle$ y $\langle\rangle$ es el vector vacío.
- $s \mathbin{++} s'$ es la concatenación y $\mathrm{rev}(s)$ es el reverso de $s$.
- $\mathrm{take}_m(s)$ y $\mathrm{drop}_m(s)$ son lo que devuelven `s.take(m)` y `s.drop(m)`.
- $\lvert A\rvert$ es el cardinal de un conjunto o la longitud de un vector.
- Un documento es $d=\langle id, ts\rangle$ con $ts=\langle w_0,\ldots,w_{t-1}\rangle$. Para $k\ge 1$, su fragmento $i$ es $g_i=\langle w_i,\ldots,w_{i+k-1}\rangle$ y su huella es $H_k(d)=\lbrace g_i \mid 0\le i\le t-k\rbrace$.
- $J(A,B)=\dfrac{\lvert A\cap B\rvert}{\lvert A\cup B\rvert}$ con $J(\emptyset,\emptyset)=0$. Para el corpus $C=\langle d_0,\ldots,d_{n-1}\rangle$ se abrevia $H_i=H_k(d_i)$ y $J_{ij}=J(H_i,H_j)$.
- **Símbolos fijos.** Cada uno de estos símbolos tiene un único significado en todo el informe: $p$ es el tope del ranking, $\tau$ el umbral, $\pi=(i,j)$ una pareja con $i\lt j$, $\mu=(i,j,J_{ij})$ una medición, $m$ el punto por donde se parte un vector (la mitad, en las versiones paralelas), $y$ el texto ya pasado a minúsculas y $\sigma$ un estado de un proceso iterativo; en esta sección $s$ solo designa un vector cualquiera.
- `==` es igualdad de valores. Dos vectores son iguales si tienen los mismos elementos **en el mismo orden**; dos conjuntos o dos mapas son iguales sin importar el orden de iteración.

**Pureza.** Todas las estructuras (`Vector`, `Set`, `Map`) son inmutables y ninguna función usa variables mutables, ciclos ni `return`. Por eso vale el modelo de sustitución: cada expresión puede reemplazarse por su valor sin cambiar el resultado del programa.

**Técnicas.**

- Las funciones recursivas de cola (`normalizar` y `fragmentos`) se argumentan con el método del invariante: estado inicial, estado final, invariante, transformación de estados y terminación.
- Las funciones sin recursión explícita se argumentan con razonamiento ecuacional sobre la semántica de los métodos de las colecciones (`map`, `flatMap`, `groupBy`, `filter`, `sortBy`, `distinct`, etc.), que se asume correcta.
- Las versiones `*Par` se argumentan demostrando que son iguales a sus versiones secuenciales.

---

## 2. Corrección de las funciones secuenciales

### 2.1 `normalizar`

**Especificación.** Sea $\mathrm{alf}(c)$ el predicado «el carácter $c$ es letra o dígito» (`isLetterOrDigit`). Para una cadena $x$, sea $W(x)$ la secuencia de las subcadenas **maximales** y no vacías de $x$ formadas solo por caracteres que cumplen $\mathrm{alf}$, en el orden en que aparecen. La especificación es

$$
\mathrm{normalizar}(x) = W(\mathrm{lower}(x))
$$

**Implementación.**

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

**Proceso iterativo.** Sea $y=\mathrm{lower}(x)$.

- Estado: $(r,w,P)$, donde $r$ es `restante`, $w$ es `palabra` (la palabra en curso, guardada al revés) y $P$ es `palabras` (las palabras ya cerradas, guardadas en orden inverso).
- Estado inicial: $\sigma_0=(y,\varepsilon,\langle\rangle)$, con $\varepsilon$ la cadena vacía.
- Estado final: $r=\varepsilon$.
- Transformación: se consume el primer carácter $c$ de $r$ y, según el caso, se agrega a $w$ (si es letra o dígito) o se cierra la palabra en curso (si no lo es).

Sea $\mathrm{un}(w)=\langle\rangle$ si $w=\varepsilon$ y $\mathrm{un}(w)=\langle\mathrm{rev}(w)\rangle$ en otro caso. Sea $\mathrm{Fin}(q)$ el predicado «$q$ no es vacía y su último carácter cumple $\mathrm{alf}$».

**Invariante.** Existe un prefijo $q$ de $y$ con $y=q\cdot r$ tal que

$$
\mathrm{rev}(P) \mathbin{++} \mathrm{un}(w) = W(q) \qquad (\mathrm{I1})
$$

$$
w\neq\varepsilon \iff \mathrm{Fin}(q) \qquad (\mathrm{I2})
$$

Es decir, $q$ es la parte ya consumida, y las palabras cerradas más la palabra en curso son exactamente las palabras de $q$.

**1. El estado inicial cumple el invariante.** Con $q=\varepsilon$: $W(\varepsilon)=\langle\rangle=\mathrm{rev}(\langle\rangle)\mathbin{++}\mathrm{un}(\varepsilon)$, y tanto $w=\varepsilon$ como $\lnot\mathrm{Fin}(\varepsilon)$ son verdaderos.

**2. La transformación conserva el invariante.** Sea un estado no final con $r=c\cdot r'$ que cumple el invariante con prefijo $q$. El nuevo prefijo es $q'=q\cdot c$.

- *Caso a: $\mathrm{alf}(c)$ y $w=\varepsilon$.* Por (I2), $q$ no termina en letra o dígito, así que $c$ inicia una palabra nueva: $W(q')=W(q)\mathbin{++}\langle c\rangle$. El nuevo estado es $(r',c,P)$ y $\mathrm{rev}(P)\mathbin{++}\langle c\rangle=W(q)\mathbin{++}\langle c\rangle=W(q')$. Además $w'=c\neq\varepsilon$ y $\mathrm{Fin}(q')$, luego (I2) se cumple.
- *Caso b: $\mathrm{alf}(c)$ y $w\neq\varepsilon$.* Por (I2), $q$ termina en letra o dígito, así que $c$ extiende la última palabra de $q$. Por (I1), $W(q)=\mathrm{rev}(P)\mathbin{++}\langle\mathrm{rev}(w)\rangle$. Entonces $W(q')=\mathrm{rev}(P)\mathbin{++}\langle\mathrm{rev}(w)\cdot c\rangle$. El nuevo $w'=c\cdot w$ cumple $\mathrm{rev}(w')=\mathrm{rev}(w)\cdot c$, y por lo tanto (I1) y (I2) se cumplen.
- *Caso c: $\lnot\mathrm{alf}(c)$.* Un separador no crea ni modifica palabras, de modo que $W(q')=W(q)$. Si $w=\varepsilon$, el nuevo estado es $(r',\varepsilon,P)$ y (I1) es (I1) del estado anterior. Si $w\neq\varepsilon$, el nuevo estado es $(r',\varepsilon,\mathrm{rev}(w)\cdot P)$ y se cumple
  $\mathrm{rev}(\mathrm{rev}(w)\cdot P)=\mathrm{rev}(P)\mathbin{++}\langle\mathrm{rev}(w)\rangle=\mathrm{rev}(P)\mathbin{++}\mathrm{un}(w)=W(q)=W(q')$.
  En ambos subcasos $w'=\varepsilon$ y $\lnot\mathrm{Fin}(q')$, así que (I2) se cumple.

**3. El estado final implica la especificación.** Si $r=\varepsilon$, entonces $q=y$. Si $w=\varepsilon$, se devuelve $\mathrm{rev}(P)=\mathrm{rev}(P)\mathbin{++}\mathrm{un}(w)=W(y)$. Si $w\neq\varepsilon$, se devuelve $\mathrm{rev}(\mathrm{rev}(w)\cdot P)=\mathrm{rev}(P)\mathbin{++}\langle\mathrm{rev}(w)\rangle=W(y)$. En los dos casos el resultado es $W(y)$. Además, $W$ solo produce subcadenas no vacías, así que no hay cadenas vacías.

**4. Terminación.** En cada llamada $\lvert r\rvert$ disminuye en uno, y la recursión se detiene cuando llega a cero.

**Traza** de `normalizar("Ab, c")`, con `minusculas = "ab, c"`:

```text
recorrer("ab, c", "",   Vector())
recorrer("b, c",  "a",  Vector())          // 'a' es letra: se agrega a la palabra
recorrer(", c",   "ba", Vector())          // 'b' es letra
recorrer(" c",    "",   Vector("ab"))      // ',' separa: se cierra "ab"
recorrer("c",     "",   Vector("ab"))      // ' ' separa y no hay palabra en curso
recorrer("",      "c",  Vector("ab"))      // 'c' es letra
=> (Vector("c","ab")).reverse = Vector("ab","c")
```

**Veredicto:** correcta.

### 2.2 `fragmentos`

**Especificación.** Para $k\ge 1$ y $ts$ de longitud $t$:

$$
\mathrm{fragmentos}(ts,k)=\langle g_0,\ldots,g_{n_f-1}\rangle,\qquad g_i=\mathrm{take}_k(\mathrm{drop}_i(ts)),\qquad n_f=\max(0,\,t-k+1)
$$

Es decir, los $t-k+1$ fragmentos en orden de aparición cuando $t\ge k$, y el vector vacío cuando $t\lt k$.

**Implementación.**

```scala
def fragmentos(ts: Vector[String], k: Int): Vector[Fragmento] = {

  @annotation.tailrec
  def ventanas(restante: Vector[String], acumulador: Vector[Fragmento]): Vector[Fragmento] =
    if (k <= 0 || restante.length < k) acumulador.reverse
    else ventanas(restante.drop(1), restante.take(k) +: acumulador)

  ventanas(ts, Vector())
}
```

**Proceso iterativo.**

- Estado: $(r,A)$, con $r$ el `restante` y $A$ el `acumulador` (en orden inverso).
- Estado inicial: $\sigma_0=(ts,\langle\rangle)$.
- Estado final: $\lvert r\rvert\lt k$.
- Transformación: $(r,A)\mapsto(\mathrm{drop}_1(r),\ \mathrm{take}_k(r)\cdot A)$.

**Invariante.** Existe $i$ con

$$
r=\mathrm{drop}_i(ts)\ \wedge\ A=\mathrm{rev}(\langle g_0,\ldots,g_{i-1}\rangle)\ \wedge\ 0\le i\le n_f
$$

**1. El estado inicial cumple el invariante.** Con $i=0$: $r=ts=\mathrm{drop}_0(ts)$, $A=\langle\rangle$ y $0\le n_f$.

**2. La transformación conserva el invariante.** Si el estado no es final, $\lvert r\rvert=t-i\ge k$, de donde $i\le t-k$ y $i+1\le t-k+1\le n_f$. Como $r$ tiene al menos $k$ elementos, $\mathrm{take}_k(r)=\mathrm{take}_k(\mathrm{drop}_i(ts))=g_i$. El nuevo estado es $(\mathrm{drop}_{i+1}(ts),\ g_i\cdot A)$ y $g_i\cdot A=\mathrm{rev}(\langle g_0,\ldots,g_i\rangle)$.

**3. El estado final implica la especificación.** Si $t-i\lt k$, entonces $i\ge t-k+1$. Si $t-k+1\ge 0$, entonces $n_f=t-k+1\le i\le n_f$, luego $i=n_f$. Si $t-k+1\lt 0$, entonces $n_f=0$ y $i=0=n_f$. En ambos casos se devuelve $\mathrm{rev}(A)=\langle g_0,\ldots,g_{n_f-1}\rangle$.

**4. Terminación.** En cada paso $\lvert r\rvert\ge k\ge 1$ y $\lvert r\rvert$ disminuye en uno, así que se alcanza $\lvert r\rvert\lt k$.

**Observación.** La condición `k <= 0` solo evita una ejecución indefinida fuera del dominio del enunciado ($k\ge 1$); en ese caso la función devuelve el vector vacío.

**Traza** de `fragmentos(Vector("a","b","c","d"), 3)`:

```text
ventanas([a,b,c,d], [])                    // 4 >= 3
ventanas([b,c,d],   [[a,b,c]])             // 3 >= 3
ventanas([c,d],     [[b,c,d],[a,b,c]])     // 2 < 3: estado final
=> reverse = [[a,b,c],[b,c,d]]             // t - k + 1 = 2 fragmentos, en orden
```

**Veredicto:** correcta para $k\ge 1$.

### 2.3 `huella` y `huellas`

```scala
def huella(d: Documento, k: Int): Huella =
  fragmentos(palabrasDoc(d), k).toSet

def huellas(c: Corpus, k: Int): Vector[Huella] =
  c.map(d => huella(d, k))
```

**Argumento.** Por 2.2, `fragmentos(palabrasDoc(d), k)` es $\langle g_0,\ldots,g_{n_f-1}\rangle$. La conversión `toSet` produce el conjunto de sus elementos, o sea

$$
\mathrm{huella}(d,k)=\lbrace g_i \mid 0\le i\lt n_f\rbrace=\lbrace g_i \mid 0\le i\le t-k\rbrace=H_k(d)
$$

Como `map` conserva la longitud y el orden, $\mathrm{huellas}(C,k)=\langle H_k(d_0),\ldots,H_k(d_{n-1})\rangle$; en particular, la posición $i$ del resultado es la huella del documento $i$.

**Veredicto:** correctas.

### 2.4 `jaccard`

```scala
def jaccard(h1: Huella, h2: Huella): Double =
{
  val interseccion = h1.intersect(h2).size
  val union = h1.size + h2.size - interseccion
  if (union == 0) 0.0 else interseccion.toDouble / union
}
```

**Argumento.** Sean $A=h_1$ y $B=h_2$. La variable `interseccion` vale $\lvert A\cap B\rvert$. Como $A\cup B=A\sqcup(B\setminus A)$ es una unión disjunta y $\lvert B\setminus A\rvert=\lvert B\rvert-\lvert A\cap B\rvert$, se tiene

$$
\lvert A\cup B\rvert=\lvert A\rvert+\lvert B\rvert-\lvert A\cap B\rvert
$$

que es el valor de `union`. Como $\lvert A\cup B\rvert\ge\max(\lvert A\rvert,\lvert B\rvert)$, se cumple que `union == 0` si y solo si $A=B=\emptyset$. Entonces:

- si ambas huellas son vacías, el resultado es $0.0=J(\emptyset,\emptyset)$ y no hay división por cero;
- en otro caso, el resultado es $\dfrac{\lvert A\cap B\rvert}{\lvert A\cup B\rvert}=J(A,B)$, con `union` mayor que cero.

Además $A\cap B\subseteq A\cup B$, así que $0\le J(A,B)\le 1$.

**Veredicto:** correcta.

### 2.5 `parejas`

```scala
def parejas(n: Int): Vector[Pareja] =
  for {
    i <- Vector.range(0, n)
    j <- Vector.range(i + 1, n)
  } yield (i, j)
```

**Argumento.** El `for` con `yield` se traduce a

`Vector.range(0, n).flatMap(i => Vector.range(i + 1, n).map(j => (i, j)))`.

Para cada $i=0,1,\ldots,n-1$ en ese orden, se genera el bloque $\langle(i,i+1),\ldots,(i,n-1)\rangle$, y el resultado es la concatenación de los bloques.

- *Contenido.* Una pareja $(a,b)$ está en el resultado si y solo si $0\le a\le n-1$ y $a+1\le b\le n-1$, es decir, si y solo si $0\le a\lt b\lt n$.
- *Sin repetidos ni $(i,i)$.* Cada pareja aparece una sola vez porque su primer componente fija el bloque y su segundo componente aparece una sola vez en el bloque; además $j\ge i+1$.
- *Orden.* Los bloques van por $i$ creciente y dentro de cada bloque por $j$ creciente, de modo que el orden es el lexicográfico.
- *Cantidad.* $\displaystyle\sum_{i=0}^{n-1}(n-1-i)=\frac{n(n-1)}{2}$.
- *Casos límite.* Si $n\le 1$, el resultado es vacío (`Vector.range(a, b)` es vacío cuando $a\ge b$).

**Veredicto:** correcta.

### 2.6 `similitudes`

```scala
def similitudes(hs: Vector[Huella], ps: Vector[Pareja]): Vector[Medicion] =
  ps.map(p => (p._1, p._2, jaccard(hs(p._1), hs(p._2))))
```

**Argumento.** `map` devuelve un vector de la misma longitud y el mismo orden que `ps`. Para cada pareja $(i,j)$ se devuelve $(i,j,J(hs(i),hs(j)))$ y, por 2.4, ese tercer componente es el índice de Jaccard de las dos huellas. Con $hs=\langle H_0,\ldots,H_{n-1}\rangle$ el tercer componente es $J_{ij}$. La precondición es que los índices de `ps` sean válidos: $0\le i\lt j\lt\lvert hs\rvert$, lo que cumplen `parejas` y `parejasCandidatas`.

**Veredicto:** correcta.

### 2.7 `indiceInvertido`

```scala
def indiceInvertido(hs: Vector[Huella]): Indice = {
  val entradas = for {
    i <- Vector.range(0, hs.length)
    f <- hs(i)
  } yield (f, i)
  entradas.groupBy(e => e._1).map(g => (g._1, g._2.map(e => e._2).toSet))
}
```

**Especificación.** Para $g\in\bigcup_i H_i$:

$$
I(g)=\lbrace i \mid 0\le i\lt n,\ g\in H_i\rbrace
$$

y el dominio del mapa es exactamente $\bigcup_i H_i$, es decir, los fragmentos que aparecen en algún documento.

**Argumento.**

1. El `for` se traduce a `Vector.range(0, n).flatMap(i => hs(i).map(f => (f, i)))`, de modo que `entradas` contiene el par $(g,i)$ exactamente una vez por cada $i$ y cada $g\in hs(i)$ (una sola vez porque `hs(i)` es un conjunto), y ningún otro par.
2. `groupBy` agrupa por el primer componente: la clave $g$ existe si y solo si hay algún $i$ con $g\in hs(i)$, y su grupo es $\lbrace(g,i)\mid g\in hs(i)\rbrace$.
3. Al proyectar al segundo componente y pasar a conjunto, el valor de $g$ es $\lbrace i\mid g\in hs(i)\rbrace=I(g)$.

**Veredicto:** correcta. Los documentos se identifican por su posición **en el vector que recibe la función**; esto es lo que hay que cuidar en la versión paralela (sección 4.4).

### 2.8 `parejasCandidatas`

```scala
def parejasCandidatas(idx: Indice): Vector[Pareja] = {
  val todas = idx.values.toVector.flatMap { docs =>
    val ordenados = docs.toVector.sorted
    parejas(ordenados.length).map(p => (ordenados(p._1), ordenados(p._2)))
  }
  todas.distinct.sorted
}
```

**Especificación.**

$$
\mathrm{Cand}(I)=\lbrace(i,j)\mid i\lt j\ \wedge\ \exists g\in\mathrm{dom}(I):\ \lbrace i,j\rbrace\subseteq I(g)\rbrace
$$

sin repetidos y en orden lexicográfico.

**Argumento.**

1. Para cada entrada con conjunto $S=I(g)$, `ordenados` es $S$ en orden estrictamente creciente, $o_0\lt o_1\lt\cdots\lt o_{\lvert S\rvert-1}$ (estricto porque $S$ es un conjunto). Por 2.5, `parejas(ordenados.length)` entrega todas las posiciones $(\alpha,\beta)$ con $\alpha\lt\beta$, y como $o$ es estrictamente creciente, $\alpha\lt\beta\iff o_\alpha\lt o_\beta$. Luego el `map` produce exactamente
   $\lbrace(x,y)\in S\times S\mid x\lt y\rbrace$.
2. `flatMap` concatena los resultados de todas las entradas; el vector `todas` contiene cada pareja de $\mathrm{Cand}(I)$ al menos una vez (varias si comparten más de un fragmento) y ninguna otra.
3. `distinct` elimina los repetidos y `sorted` ordena con el orden lexicográfico de las parejas de enteros. El resultado es $\mathrm{Cand}(I)$ sin repetidos y en orden.

**Observación importante.** El resultado depende solo del **conjunto** $\mathrm{Cand}(I)$ y no del orden en que se recorre `idx.values`: un vector sin repetidos y ordenado es único para cada conjunto. Por eso dos mapas iguales, aunque se hayan construido de distinta forma, producen exactamente el mismo vector (se usa en 4.5).

**Veredicto:** correcta.

### 2.9 `ranking`

```scala
def ranking(ss: Vector[Medicion], umbral: Double, p: Int): Vector[Medicion] = {
  val queAlcanzan = ss.filter(m => m._3 >= umbral)
  val ordenadas = queAlcanzan.sortBy(m => (-m._3, m._1, m._2))
  if (p <= 0) Vector() else ordenadas.take(p)
}
```

**Especificación.** Sea $R=\lbrace \mu\in ss\mid J_\mu\ge\tau\rbrace$, donde $J_\mu$ es el tercer componente de la medición $\mu$. El resultado debe ser los primeros $p$ elementos de $R$ ordenados de mayor a menor similitud, con los empates rotos por posición $(i,j)$ ascendente.

**Argumento.**

1. `filter` deja exactamente los elementos de $R$.
2. Se ordena por la clave $\kappa(\mu)=(-J_\mu,\ i_\mu,\ j_\mu)$ con orden lexicográfico. Entonces, si $\mu$ queda antes que $\mu'$, o bien $J_\mu\gt J_{\mu'}$, o bien $J_\mu=J_{\mu'}$ y $(i_\mu,j_\mu)$ es menor que $(i_{\mu'},j_{\mu'})$. Es decir, similitud decreciente y empates por posición.
3. `take(p)` conserva los primeros $\min(p,\lvert R\rvert)$ elementos de la secuencia ordenada, que son los $p$ mejores. Si $p\le 0$, el resultado es vacío.
4. *Independencia del orden de llegada.* Las mediciones que producen `similitudes(·, parejas(n))` y `similitudes(·, parejasCandidatas(·))` no repiten parejas, así que $\kappa$ es inyectiva sobre $R$ y define un orden total estricto. El resultado depende solo del **conjunto** $R$ y no del orden de $ss$.

**Veredicto:** correcta.

### 2.10 `detectarDirecto` y `detectarConIndice`

```scala
def detectarDirecto(c: Corpus, k: Int, umbral: Double, p: Int): Vector[Medicion] = {
  val hs = huellas(c, k)
  ranking(similitudes(hs, parejas(c.length)), umbral, p)
}

def detectarConIndice(c: Corpus, k: Int, umbral: Double, p: Int): Vector[Medicion] = {
  val hs = huellas(c, k)
  val candidatas = parejasCandidatas(indiceInvertido(hs))
  ranking(similitudes(hs, candidatas), umbral, p)
}
```

**Argumento para `detectarDirecto`.** Por 2.3, $hs(i)=H_i$. Por 2.5 y 2.6, `similitudes(hs, parejas(n))` contiene la medición $(i,j,J_{ij})$ de **todas** las parejas $i\lt j$. Por 2.9, `ranking` devuelve las que cumplen $J_{ij}\ge\tau$, de mayor a menor similitud y truncadas a $p$. Es la definición 1.1.5 del enunciado, luego `detectarDirecto` es correcta.

**Argumento para `detectarConIndice`.** Es lo mismo pero comparando solo $\mathrm{Cand}(I)$ (2.7 y 2.8). Su corrección se sigue de la sección 3.3.

**Traza** de `detectarConIndice` sobre el Ejemplo 1 del enunciado ($k=3$, $\tau=0.2$, $p=5$), con $d_0$ = «el gato duerme en el sofa», $d_1$ = «el gato duerme en la alfombra» y $d_2$ = «la lluvia moja el parque»:

```text
huellas(C, 3)                       // H0 y H1 con 4 fragmentos cada una; H2 con 3
  H0 = {(el,gato,duerme), (gato,duerme,en), (duerme,en,el), (en,el,sofa)}
  H1 = {(el,gato,duerme), (gato,duerme,en), (duerme,en,la), (en,la,alfombra)}
  H2 = {(la,lluvia,moja), (lluvia,moja,el), (moja,el,parque)}
indiceInvertido(hs)                 // 9 fragmentos distintos
  (el,gato,duerme) -> {0,1};  (gato,duerme,en) -> {0,1};  los otros 7 -> un solo documento
parejasCandidatas(idx)              // todas = Vector((0,1),(0,1)); distinct y sorted
  => Vector((0,1))                  // (0,2) y (1,2) no se comparan: J = 0 por 3.2
similitudes(hs, Vector((0,1)))      // |H0 ∩ H1| = 2, |H0 ∪ H1| = 4 + 4 - 2 = 6
  => Vector((0,1,0.333))            // 2/6 ≈ 0.333
ranking(ss, 0.2, 5)                 // 0.333 >= 0.2 se conserva; p = 5 > 0: take(5)
  => Vector((0,1,0.333))
```

`detectarDirecto` calcularía las tres parejas; $(0,2)$ y $(1,2)$ tendrían similitud $0\lt\tau$ y `ranking` las descartaría, de modo que el resultado es el mismo, como establece 3.3. Esta traza recorre `huellas`, `huella` (y con ella `fragmentos`), `indiceInvertido`, `parejasCandidatas`, `parejas`, `similitudes`, `jaccard` y `ranking`.

**Veredicto:** correctas (la segunda, con la condición $\tau\gt 0$ para que sea igual a la primera; ver 3.3).

---

## 3. Las dos propiedades que sostienen el diseño

### 3.1 Tamaño de la huella

**Enunciado.** Sea $n_f=\max(0,\,t-k+1)$. Entonces

$$
\lvert H_k(d)\rvert\le n_f
$$

con igualdad si y solo si el documento no repite ningún fragmento. Para $t\ge k-1$ se tiene $n_f=t-k+1$, que es la cota escrita en el enunciado del proyecto; para $t\lt k-1$ el valor $t-k+1$ es negativo y la cota correcta es $n_f=0$.

**Demostración.** Por 2.2, $H_k(d)$ es la imagen de la función $f:\lbrace 0,\ldots,n_f-1\rbrace\to\mathrm{Fragmento}$ dada por $f(i)=g_i$. La imagen de una función tiene a lo sumo tantos elementos como su dominio, de modo que $\lvert H_k(d)\rvert\le n_f$.

- Si $f$ es inyectiva (ningún fragmento se repite), la imagen tiene exactamente $n_f$ elementos.
- Si $\lvert H_k(d)\rvert=n_f$ y $f$ no fuera inyectiva, habría dos posiciones distintas con el mismo fragmento y la imagen tendría a lo sumo $n_f-1$ elementos, una contradicción. Entonces $f$ es inyectiva.

Que $f$ sea inyectiva significa que ningún fragmento aparece en dos posiciones, es decir, que el documento no repite ningún fragmento. $\blacksquare$

### 3.2 Parejas no candidatas tienen similitud cero

**Enunciado.** Si $(i,j)$ con $i\lt j$ no es candidata, entonces $J_{ij}=0$.

**Demostración.** Por 2.7, $i\in I(g)\iff g\in H_i$ para todo fragmento $g$. Que $(i,j)$ no sea candidata significa que no existe $g$ con $\lbrace i,j\rbrace\subseteq I(g)$, o sea, que no existe $g$ con $g\in H_i$ y $g\in H_j$. Entonces $H_i\cap H_j=\emptyset$ y

$$
J_{ij}=\frac{0}{\lvert H_i\cup H_j\rvert}=0
$$

(si ambas huellas son vacías, $J_{ij}=0$ por definición). $\blacksquare$

### 3.3 `detectarDirecto` y `detectarConIndice` dan el mismo ranking

**Enunciado.** Para todo corpus, $k\ge 1$, $p$ y todo umbral $\tau\gt 0$:

$$
\mathrm{detectarDirecto}(C,k,\tau,p)=\mathrm{detectarConIndice}(C,k,\tau,p)
$$

**Demostración.** Sea $M_D$ el conjunto de mediciones de todas las parejas y $M_I\subseteq M_D$ el de las parejas candidatas. En ambos casos la medición de una pareja es la misma, $(i,j,J_{ij})$, calculada con la misma función `jaccard` sobre las mismas huellas, así que los valores `Double` son idénticos, no solo aproximados.

- Sea $\mu=(i,j,J_{ij})\in M_D$ con $J_{ij}\ge\tau\gt 0$. Por 3.2 (contrarrecíproco), $J_{ij}\neq 0$ implica que $(i,j)$ es candidata, o sea $\mu\in M_I$.
- Recíprocamente, $M_I\subseteq M_D$.

Por lo tanto, $\lbrace \mu\in M_D\mid J_\mu\ge\tau\rbrace=\lbrace \mu\in M_I\mid J_\mu\ge\tau\rbrace$. Por 2.9, `ranking` depende solo de ese conjunto, y los dos vectores resultantes son iguales. $\blacksquare$

**Nota sobre $\tau=0$.** Si $\tau=0$, `detectarDirecto` incluye también parejas con similitud $0$ (hasta completar $p$), mientras que `detectarConIndice` no las ve. Por eso la igualdad se enuncia para $\tau\gt 0$, que es el caso de uso del problema.

---

## 4. Corrección de las versiones paralelas

Las versiones paralelas no se demuestran desde cero: se prueba que cada una es **igual** a su versión secuencial, y entonces hereda su corrección. Esta sección argumenta equivalencia de valores; la ganancia en tiempo se trata en el informe de paralelización.

### 4.1 Dos hechos que se usan en todas las pruebas

**Pureza de `parallel`.** `parallel(a, b)` evalúa `a` y `b` (posiblemente al mismo tiempo) y devuelve la pareja de sus valores. Todas las expresiones que se pasan a `parallel` son puras: solo leen estructuras inmutables y devuelven valores nuevos, sin variables compartidas ni efectos. No hay condiciones de carrera y el resultado no depende de cómo se planifiquen las tareas. Por el modelo de sustitución, $\mathrm{parallel}(a,b)$ equivale a la pareja $(a,b)$.

**Propiedades de las colecciones.** Para todo vector $v$, toda función $f$ y todo $m\ge 0$:

$$
v=\mathrm{take}_m(v)\mathbin{++}\mathrm{drop}_m(v) \qquad (\mathrm{L1})
$$

$$
(u\mathbin{++}u').\mathrm{map}(f)=u.\mathrm{map}(f)\mathbin{++}u'.\mathrm{map}(f) \qquad (\mathrm{L2})
$$

### 4.2 `huellasPar`

```scala
def huellasPar(c: Corpus, k: Int): Vector[Huella] = {
  val mitad = c.length / 2
  val (izq, der) = parallel(huellas(c.take(mitad), k), huellas(c.drop(mitad), k))
  izq ++ der
}
```

**Afirmación.** $\mathrm{huellasPar}(c,k)=\mathrm{huellas}(c,k)$.

**Demostración.** Sea $m=\lfloor\lvert c\rvert/2\rfloor$ el valor de `mitad`. Por 4.1, `izq` $=\mathrm{huellas}(\mathrm{take}_m(c),k)$ y `der` $=\mathrm{huellas}(\mathrm{drop}_m(c),k)$. Como `huellas` es un `map` (2.3), por (L2) y (L1):

$$
\mathrm{izq}\mathbin{++}\mathrm{der}=\mathrm{take}_m(c).\mathrm{map}(h)\mathbin{++}\mathrm{drop}_m(c).\mathrm{map}(h)=\big(\mathrm{take}_m(c)\mathbin{++}\mathrm{drop}_m(c)\big).\mathrm{map}(h)=c.\mathrm{map}(h)
$$

con $h(d)=\mathrm{huella}(d,k)$. El caso $c=\langle\rangle$ (o $\lvert c\rvert=1$, con $m=0$) también se cumple porque $\mathrm{take}_0$ es vacío y $\mathrm{drop}_0$ es el vector completo. La función no es recursiva, luego no hay problema de terminación. $\blacksquare$

### 4.3 `similitudesPar`

```scala
def similitudesPar(hs: Vector[Huella], ps: Vector[Pareja], corte: Int): Vector[Medicion] =
  if (ps.length <= Math.max(corte, 1)) similitudes(hs, ps)
  else {
    val mitad = ps.length / 2
    val (izq, der) = parallel(
      similitudesPar(hs, ps.take(mitad), corte),
      similitudesPar(hs, ps.drop(mitad), corte))
    izq ++ der
  }
```

**Afirmación.** Para todo `corte`, $\mathrm{similitudesPar}(hs,ps,\mathrm{corte})=\mathrm{similitudes}(hs,ps)$.

**Demostración.** Por inducción fuerte sobre $\lvert ps\rvert$.

- *Caso base:* $\lvert ps\rvert\le\max(\mathrm{corte},1)$. La función devuelve directamente $\mathrm{similitudes}(hs,ps)$.
- *Caso de inducción:* $\lvert ps\rvert\gt\max(\mathrm{corte},1)\ge 1$, así que $\lvert ps\rvert\ge 2$ y $m=\lfloor\lvert ps\rvert/2\rfloor\ge 1$. Entonces $\lvert\mathrm{take}_m(ps)\rvert=m\lt\lvert ps\rvert$ y $\lvert\mathrm{drop}_m(ps)\rvert=\lvert ps\rvert-m\lt\lvert ps\rvert$, y la hipótesis de inducción se aplica a las dos mitades. Por 4.1, (L1) y (L2), con $f(\pi)=(\pi_1,\pi_2,J(hs(\pi_1),hs(\pi_2)))$:

$$
\mathrm{izq}\mathbin{++}\mathrm{der}=\mathrm{take}_m(ps).\mathrm{map}(f)\mathbin{++}\mathrm{drop}_m(ps).\mathrm{map}(f)=ps.\mathrm{map}(f)=\mathrm{similitudes}(hs,ps)
$$

**Terminación.** En cada llamada recursiva la longitud de `ps` baja estrictamente, como se vio. El `Math.max(corte, 1)` es lo que garantiza esto cuando `corte` es $0$ o negativo: sin él, un vector de longitud $1$ se partiría en uno vacío y uno igual a sí mismo, y la recursión no terminaría.

**Orden.** El resultado conserva el orden de `ps`, que es lo que exige el enunciado. $\blacksquare$

### 4.4 `fusionar` e `indiceInvertidoPar`

#### 4.4.1 `fusionar`

```scala
def fusionar(i1: Indice, i2: Indice): Indice =
  i2.foldLeft(i1) { (acc, entrada) =>
    acc.updated(entrada._1, acc.getOrElse(entrada._1, Set.empty[Int]) ++ entrada._2)
  }
```

Para un índice $I$ se escribe $\bar I(g)=I(g)$ si $g\in\mathrm{dom}(I)$ y $\bar I(g)=\emptyset$ si no.

**Lema F.** Para todo fragmento $g$:

$$
\overline{\mathrm{fusionar}(I_1,I_2)}(g)=\bar I_1(g)\cup\bar I_2(g)
$$

y el dominio del resultado es $\mathrm{dom}(I_1)\cup\mathrm{dom}(I_2)$.

**Demostración.** El `foldLeft` recorre las entradas de $I_2$ en algún orden de iteración, una vez cada una (las claves de un mapa son distintas). Sea $\mathrm{acc}_j$ el acumulador después de procesar $j$ entradas. Se prueba por inducción sobre $j$ que, para todo $g$,

$$
\overline{\mathrm{acc}_j}(g)=\bar I_1(g)\cup X_j(g),\qquad X_j(g)=\begin{cases}\bar I_2(g) & \text{si } g \text{ ya fue procesada}\\ \emptyset & \text{si no}\end{cases}
$$

- *Base ($j=0$):* $\mathrm{acc}_0=I_1$ y $X_0\equiv\emptyset$.
- *Paso:* se procesa la entrada $(g_0,S)$ con $S=I_2(g_0)$. Se actualiza solo la clave $g_0$ con $\bar{\mathrm{acc}_j}(g_0)\cup S=\bar I_1(g_0)\cup\emptyset\cup S$, porque $g_0$ aún no había sido procesada, y las demás claves no cambian. `updated` agrega la clave si no existía y nunca elimina claves.

Al terminar, todas las claves de $I_2$ fueron procesadas, y queda $\bar I_1(g)\cup\bar I_2(g)$. $\blacksquare$

**Consecuencias (el punto que pide el enunciado).** Como el valor de cada clave en el resultado es la **unión** de los dos conjuntos y la unión de conjuntos es asociativa, conmutativa e idempotente con neutro $\emptyset$, se cumple para todos los índices $I_1,I_2,I_3$:

$$
\mathrm{fusionar}(I_1,I_2)=\mathrm{fusionar}(I_2,I_1)
$$

$$
\mathrm{fusionar}(\mathrm{fusionar}(I_1,I_2),I_3)=\mathrm{fusionar}(I_1,\mathrm{fusionar}(I_2,I_3))
$$

$$
\mathrm{fusionar}(I_1,\mathrm{Map}())=I_1
$$

Es decir, los índices con `fusionar` forman un monoide conmutativo. Esto significa que:

1. el resultado **no depende del orden de iteración** de `i2` en el `foldLeft` (un `Map` no especifica ese orden);
2. el resultado **no depende de dónde se parta el corpus** ni de cómo se agrupen las fusiones: cualquier reparto en partes produce el mismo índice.

#### 4.4.2 `indiceInvertidoPar`

```scala
def indiceInvertidoPar(hs: Vector[Huella]): Indice = {
  val mitad = hs.length / 2
  val (izq, der) = parallel(
    indiceInvertido(hs.take(mitad)),
    indiceInvertido(hs.drop(mitad)).map(e => (e._1, e._2.map(i => i + mitad))))
  fusionar(izq, der)
}
```

**Afirmación.** $\mathrm{indiceInvertidoPar}(hs)=\mathrm{indiceInvertido}(hs)$.

**Demostración.** Sea $n=\lvert hs\rvert$, $m=\lfloor n/2\rfloor$ y $I(g)=\lbrace i\mid 0\le i\lt n,\ g\in hs(i)\rbrace$. Por 4.1, `izq` e `der` se calculan como si fueran secuenciales.

*Mitad izquierda.* Para $0\le i\lt m$ se tiene $\mathrm{take}_m(hs)(i)=hs(i)$: las posiciones coinciden con las del corpus completo y no necesitan corrección. Por 2.7:

$$
I_L(g)=\lbrace i\mid 0\le i\lt m,\ g\in hs(i)\rbrace
$$

*Mitad derecha.* Para $0\le j\lt n-m$ se tiene $\mathrm{drop}_m(hs)(j)=hs(m+j)$. Por 2.7, el índice local es

$$
I_R(g)=\lbrace j\mid 0\le j\lt n-m,\ g\in hs(m+j)\rbrace
$$

y tras desplazar cada posición en $m$ (`e._2.map(i => i + mitad)`), con el cambio de variable $i=m+j$, que es una biyección entre $\lbrace 0,\ldots,n-m-1\rbrace$ y $\lbrace m,\ldots,n-1\rbrace$:

$$
I'_R(g)=\lbrace m+j\mid 0\le j\lt n-m,\ g\in hs(m+j)\rbrace=\lbrace i\mid m\le i\lt n,\ g\in hs(i)\rbrace
$$

*Fusión.* Por el Lema F, para todo $g$ el índice fusionado vale $I_L(g)\cup I'_R(g)$, y como $[0,m)\cup[m,n)=[0,n)$,

$$
I_L(g)\cup I'_R(g)=\lbrace i\mid 0\le i\lt n,\ g\in hs(i)\rbrace=I(g)
$$

El dominio es $\mathrm{dom}(I_L)\cup\mathrm{dom}(I_R)$, o sea, los fragmentos que están en alguna huella de la mitad izquierda o de la derecha, que son exactamente los de $\mathrm{dom}(I)$. Los casos $n=0$ y $n=1$ ($m=0$) funcionan porque la mitad izquierda queda vacía y el desplazamiento es $0$. $\blacksquare$

**Por qué el desplazamiento es indispensable.** Sin él, los documentos de la mitad derecha quedarían identificados con su posición local y no con la del corpus. Por ejemplo, con los cuatro documentos del Ejemplo 2 del enunciado ($m=2$), los fragmentos que comparten $d_2$ y $d_3$ quedarían asociados a $\lbrace 0,1\rbrace$ en lugar de $\lbrace 2,3\rbrace$: se obtendría la pareja $(0,1)$ (que ya era candidata) y se perdería la pareja $(2,3)$, cuya similitud es $0.5$. Ningún tipo detecta ese error, porque ambos son `Set[Int]`, y es el desplazamiento el que preserva la correspondencia exacta con los documentos originales.

### 4.5 `detectarDirectoPar` y `detectarConIndicePar`

```scala
def detectarDirectoPar(c: Corpus, k: Int, umbral: Double, p: Int, corte: Int): Vector[Medicion] = {
  val hs = huellasPar(c, k)
  val ps = parejas(c.length)
  ranking(similitudesPar(hs, ps, corte), umbral, p)
}

def detectarConIndicePar(c: Corpus, k: Int, umbral: Double, p: Int, corte: Int): Vector[Medicion] = {
  val hs = huellasPar(c, k)
  val idx = indiceInvertidoPar(hs)
  val ps = parejasCandidatas(idx)
  ranking(similitudesPar(hs, ps, corte), umbral, p)
}
```

**Afirmación.** Para todo `corte`:

$$
\mathrm{detectarDirectoPar}=\mathrm{detectarDirecto}\qquad\text{y}\qquad\mathrm{detectarConIndicePar}=\mathrm{detectarConIndice}
$$

**Demostración.** Se sustituye cada etapa paralela por su equivalente secuencial.

- `huellasPar(c, k)` $=$ `huellas(c, k)` (4.2).
- `similitudesPar(hs, ps, corte)` $=$ `similitudes(hs, ps)` (4.3), con el mismo `ps`, ya que `parejas` es secuencial y es la misma función en las dos versiones.
- `indiceInvertidoPar(hs)` $=$ `indiceInvertido(hs)` como **mapas** (4.4). Los dos mapas pueden recorrerse en distinto orden, pero `parejasCandidatas` solo depende del conjunto $\mathrm{Cand}(I)$ (observación de 2.8), así que la lista de candidatas es el mismo vector.
- `ranking` es la misma función y recibe argumentos iguales.

Con esto, cada versión paralela produce exactamente el mismo `Vector` (mismos elementos, mismo orden) que su versión secuencial. $\blacksquare$

**Corolario.** Para $\tau\gt 0$, por 3.3, las cuatro funciones `detectarDirecto`, `detectarConIndice`, `detectarDirectoPar` y `detectarConIndicePar` devuelven el mismo ranking.

---

## 5. Resumen

| Función | Técnica de argumentación | Veredicto |
|---|---|---|
| `normalizar` | Invariante de ciclo | Correcta |
| `fragmentos` | Invariante de ciclo | Correcta para k ≥ 1 |
| `huella`, `huellas` | Razonamiento ecuacional | Correctas |
| `jaccard` | Inclusión-exclusión | Correcta |
| `parejas` | Doble inclusión, orden y conteo | Correcta |
| `similitudes` | Razonamiento ecuacional | Correcta |
| `indiceInvertido` | Razonamiento ecuacional | Correcta |
| `parejasCandidatas` | Doble inclusión | Correcta |
| `ranking` | Orden total sobre la clave | Correcta |
| `detectarDirecto` | Composición | Correcta |
| `detectarConIndice` | Propiedad 3.2 y corolario 3.3 | Correcta para τ > 0 |
| `huellasPar` | Propiedades de `map`, `take`, `drop` | Igual a `huellas` |
| `similitudesPar` | Inducción fuerte sobre la longitud | Igual a `similitudes` |
| `fusionar` | Inducción sobre las entradas | Unión por clave: conmutativa y asociativa |
| `indiceInvertidoPar` | Cambio de variable $i=m+j$ y Lema F | Igual a `indiceInvertido` |
| `detectarDirectoPar`, `detectarConIndicePar` | Sustitución de etapas | Iguales a sus versiones secuenciales |

---

## 6. Pruebas

Las pruebas de software están en `SimilitudTest` (versiones secuenciales) y `SimilitudParTest` (versiones paralelas), en el paquete `proyecto` de `src/test/scala`. Cada función tiene al menos cinco casos con valor esperado conocido, y todas se ejecutan con `./gradlew test`. Además hay pruebas de igualdad entre versiones: `detectarDirecto` contra `detectarConIndice` con $\tau\gt 0$, que respaldan la sección 3.3, y cada versión `*Par` contra su versión secuencial, que respaldan la sección 4.5.
