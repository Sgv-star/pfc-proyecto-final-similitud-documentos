# Conclusiones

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

## 1. Lo que salió distinto de lo que esperábamos

Antes de medir suponíamos que las dos optimizaciones del enunciado se sumaban:
el índice invertido descarta parejas y el paralelismo reparte las que quedan, de
modo que la solución con índice en paralelo debía ser la más rápida de las
cuatro. Las mediciones dijeron otra cosa. Para $n = 400$, $t = 500$, $v = 40$ y
$k = 4$, la solución directa paralela tarda $468.8$ ms, mientras que la solución
con índice paralela tarda $1175.4$ ms: **la versión con índice, aun
paralelizada, es más lenta que la directa paralela**. La razón está en dónde se
mueve el cuello de botella. En la solución directa, comparar parejas es la etapa
dominante —$4254.7$ de los $5859.9$ ms, cerca del $73\,\%$ del total— y ahí el
paralelismo rinde casi linealmente ($4254.7 \to 411.0$ ms, un $90.3\,\%$ menos).
Cuando el índice descarta el $91\,\%$ de las parejas,
comparar deja de ser el problema: el tiempo se va en construir el índice
($885.0$ ms, de los cuales solo se paraleliza el $11\,\%$) y en ordenar el
ranking, que dejamos secuencial. Es decir, el índice no solo elimina trabajo:
**traslada el costo a una etapa que casi no paralelizamos**.

La ley de Amdahl con la fracción secuencial medida explica el resultado sin
suposiciones: $f \approx 0.019$ en la solución directa (techo práctico
$\approx 12.5\times$, coherente con los $12.5\times$ medidos) y $f \approx 0.64$
en la solución con índice (techo $\approx 1.52\times$, y medimos $1.52\times$).
Con el índice puesto, el paralelismo ya está prácticamente agotado; seguir
añadiendo hilos no compra casi nada. Otra sorpresa menor: el índice tampoco
siempre conviene. Para $n = 50$ la solución con índice secuencial ($173.4$ ms)
es más lenta que la directa ($116.4$ ms), porque construir el índice cuesta más
de lo que ahorra cuando hay pocos documentos.

## 2. Qué decisión de diseño cambiaríamos

Si volviéramos a empezar, **mediríamos primero el desglose por etapas y
optimizaríamos la etapa dominante antes de elegir qué paralelizar**. Nos pasó
que dedicamos el esfuerzo a `similitudesPar` —la parte vistosa y la que el
enunciado sugiere— cuando en la solución con índice esa etapa ya era pequeña.
Con la tabla de la sección 6 del informe de paralelización en la mano, el orden
de prioridades habría sido distinto: paralelizar de verdad la construcción del
índice invertido (hoy solo mejora un $11\,\%$) y el `ranking`, que se volvió el
tramo secuencial que limita la ganancia total.

También cambiaríamos la forma de usar `common`: hoy `huellasPar` e
`indiceInvertidoPar` dividen con `parallel`, que internamente crea una tarea
para la mitad derecha y calcula la izquierda en el hilo actual. Es correcto y
equivalente, pero si el objetivo es que se lea explícitamente el patrón de
tareas, conviene escribir `task` sobre una mitad y resolver la otra
directamente. Es un cambio cosmético para el resultado, pero deja el código
alineado con lo que un revisor espera ver.

## 3. Dónde está el límite de esta solución

El límite no es el número de núcleos sino la **complejidad y la memoria**. La
solución directa enumera las $\binom{n}{2}$ parejas y guarda una `Medicion`
por cada una; el índice guarda, por cada fragmento distinto, el conjunto de
documentos que lo contienen. Con documentos de $t = 500$ palabras y $k = 4$
cada documento aporta hasta $497$ fragmentos, así que el índice crece como
$n \cdot (t-k+1)$ entradas antes de fusionar. En una máquina de escritorio como
la usada (16 núcleos lógicos, JVM de 64 bits), estimamos que el enfoque deja de
ser cómodo en el orden de **unos pocos miles de documentos**: la lista de
parejas y el índice dejan de caber con holgura en memoria y el costo de las
operaciones de conjuntos de Jaccard domina cualquier ganancia de los hilos. La
medición se detuvo en $n = 400$ justamente porque más allá el tiempo y la
memoria crecen de forma cuadrática y el experimento deja de ser representativo.

Para pasar de ahí hay que cambiar el algoritmo, no añadir hilos:

- **MinHash + LSH** (bandas) para estimar Jaccard y generar candidatas en
  tiempo cercano a lineal, en lugar de comparar todas las parejas.
- **Índice invertido sobre hashes de fragmentos** con postings comprimidos, y
  procesar el ranking de forma externa o por streaming en vez de materializar
  todas las mediciones.
- **Distribución** del índice y de las comparaciones entre máquinas si el
  corpus supera la memoria de una sola.

La ley de Amdahl ya avisa que, con $f \approx 0.64$ en la versión con índice,
paralelizar más las comparaciones no rescata el enfoque; el salto tiene que ser
algorítmico.

## 4. Qué quedó sin resolver

- El `ranking` sigue siendo secuencial. Es corto (se trunca a $p$) y ordenar
  pocos elementos no justifica paralelizarlo, pero en la solución con índice es
  una fracción no despreciable del tiempo total y quedó como deuda.
- La construcción del índice apenas se paraleliza ($11\,\%$). La división en
  dos mitades y la fusión funcionan y son correctas —incluida la corrección del
  desplazamiento de posiciones de la mitad derecha—, pero no explotan los
  núcleos como sí lo hace `similitudesPar`.
- No exploramos empíricamente el régimen de miles de documentos ni alternativas
  aproximadas (MinHash/LSH); el límite de la sección 3 es una estimación
  razonada a partir de la complejidad y de la memoria, no una medición.
- El `corte` elegido ($128$) es estable entre $32$ y $512$ para $n = 400$, pero
  no verificamos si ese valor sigue siendo bueno para corpus mucho más grandes
  o mucho más pequeños; en corpus pequeños el overhead de crear tareas puede
  superar la ganancia.

En resumen: el proyecto cumple el contrato —las cuatro soluciones dan el mismo
resultado y las versiones paralelas pasan las pruebas— y la paralelización de
las comparaciones es la que mejor rinde. La lección que nos llevamos es que
**medir el desglose por etapas antes de paralelizar evita optimizar la parte
equivocada**, y que el índice invertido, bien usado, cambia el problema de
sitio: deja de ser cuestión de cuántos hilos hay y pasa a ser cuestión de qué
tan rápido se construye y se recorre el índice.
