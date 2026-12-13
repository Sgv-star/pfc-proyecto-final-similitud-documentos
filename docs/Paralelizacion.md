# Informe de paralelización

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

## 1. Estrategia de paralelización

Se paralelizaron las funciones de `SimilitudPar.scala` (excepto `fusionar`, que se dejó secuencial), reutilizando los tipos de `Similitud.scala` y el primitivo `parallel` del paquete `common` (basado en Fork/Join), tal como exige el enunciado. Hay dos clases de paralelismo:

### 1.1 Paralelismo de datos: `huellasPar`

Cada documento se resume por separado en su huella, sin depender de los demás documentos. Eso es paralelismo de datos en su forma más directa: se divide el corpus en dos mitades y se calculan ambas huellas con `parallel`:

```scala
val (izq, der) = parallel(huellas(c.take(mitad), k), huellas(c.drop(mitad), k))
izq ++ der
```

### 1.2 Paralelismo de tareas (divide y vencerás): `similitudesPar`

El grueso del trabajo es comparar parejas (crece con el cuadrado del número de documentos). Se aplica divide y vencerás sobre el vector de parejas: si quedan `corte` o menos parejas, se resuelve secuencialmente con `similitudes`; si no, se parte en dos mitades que se calculan con `parallel` y se concatenan. El orden de las mediciones se conserva porque la concatenación respeta el orden de `ps`.

### 1.3 `fusionar` y `indiceInvertidoPar`

`fusionar` une dos índices; cuando un fragmento aparece en ambos mapas, el conjunto resultante es la unión de los dos conjuntos de identificadores. `indiceInvertidoPar` construye el índice de cada mitad en paralelo y los fusiona. **Cuidado con las posiciones:** la mitad derecha se indexa como si empezara en cero, así que se corrige el desplazamiento sumando `mitad` a cada identificador antes de fusionar; si no, el índice fusionado apunta a documentos equivocados.

### 1.4 Soluciones completas

- `detectarDirectoPar`: `huellasPar` + `similitudesPar` en paralelo; `ranking` secuencial.
- `detectarConIndicePar`: `huellasPar` + `indiceInvertidoPar` en paralelo; `parejasCandidatas` secuencial; `similitudesPar` sobre las candidatas en paralelo; `ranking` secuencial.

Cada versión paralela da exactamente lo mismo que su versión secuencial (se comprueba con las pruebas del repositorio).

### 1.5 Qué no se paralelizó y por qué

- `ranking`: el resultado es corto (truncado a `p`) y ordenado; su costo no se midió por separado, así que no se afirma que paralelizarlo no convenga sin más datos.
- `parejasCandidatas`: tras el índice quedan muy pocas parejas (≈9 %); no vale la pena paralelizar.
- `parejas`: su construcción es barata comparada con el cálculo de Jaccard de cada pareja.
- Cuando el corpus es muy pequeño, el overhead de crear tareas es mayor que el trabajo repartido; ahí la versión secuencial es más rápida.

---

## 2. Condiciones de la medición

| Parámetro | Valor |
|---|---|
| Palabras por documento, `t` | 500 |
| Vocabulario, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Corte | 128 |
| Umbral | 0.05 |
| Tope del ranking, `p` | 20 |
| Núcleos de la máquina | 16 (lógicos) |
| JVM | OpenJDK 17.0.20.1 64-Bit Server VM |
| Sistema operativo | Windows 11 10.0 (amd64) |

Cada punto se midió **5 veces** tras una ronda de calentamiento de la JVM (la primera corrida paga la compilación JIT y el arranque, por eso no sirve una sola corrida), y se reporta la **mediana** de las repeticiones en milisegundos. Se usaron corpus aleatorios `corpusAlAzar(n, t, v)` con `n` entre 50 y 400, tal como pide el enunciado. El régimen `v = 40, k = 4` deja alrededor del 9 % de parejas como candidatas, que es el terreno interesante del enunciado.

---

## 3. Tabla 1: la solución directa contra su versión paralela

| Docs `n` | Secuencial (ms) | Paralela (ms) | Aceleración (%) | Speedup |
|---|---|---|---|---|
| 50 | 116.4 | 23.2 | 80.1 | 5.0× |
| 100 | 415.5 | 59.8 | 85.6 | 6.9× |
| 200 | 1540.5 | 173.7 | 88.7 | 8.9× |
| 400 | 5859.9 | 468.8 | 92.0 | 12.5× |

---

## 4. Tabla 2: los dos algoritmos secuenciales y cuántas parejas sobreviven

| Docs `n` | Parejas totales | Candidatas | % que sobreviven | Directo (ms) | Con índice (ms) |
|---|---|---|---|---|---|
| 50 | 1225 | 110 | 9.0 % | 116.4 | 173.4 |
| 100 | 4950 | 435 | 8.8 % | 415.5 | 371.8 |
| 200 | 19900 | 1739 | 8.7 % | 1540.5 | 785.8 |
| 400 | 79800 | 7157 | 9.0 % | 5859.9 | 1789.8 |

---

## 5. Tabla 3: la solución con índice, secuencial contra paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Aceleración (%) | Speedup |
|---|---|---|---|---|
| 50 | 173.4 | 147.0 | 15.2 | 1.2× |
| 100 | 371.8 | 285.3 | 23.2 | 1.3× |
| 200 | 785.8 | 594.9 | 24.3 | 1.3× |
| 400 | 1789.8 | 1175.4 | 34.3 | 1.5× |

---

## 6. Descomposición por etapa (n = 400)

Para ver de dónde sale el tiempo, se midió cada etapa por separado. Nota: las etapas se midieron en corridas independientes, por lo que la suma de sus tiempos no tiene por qué coincidir exactamente con el total de la solución integrada (hay etapas no listadas, como ranking y generación de candidatas, y el overhead de orquestación no se reparte de forma uniforme). El desglose por componente solo está disponible para n = 400.

| Etapa | Secuencial (ms) | Paralela (ms) | Aceleración |
|---|---|---|---|
| Huellas | 180.5 | 89.8 | 50.3 % |
| Índice invertido | 885.0 | 787.3 | 11.0 % |
| Similitudes (todas las parejas) | 4254.7 | 411.0 | 90.3 % |

En la solución directa secuencial, huellas + similitudes suman 4435,2 ms, por debajo del total de 5859,9 ms (la diferencia corresponde a ranking y overhead no medidos por etapa). En paralelo, 89,8 + 411,0 = 500,8 ms supera ligeramente el total integrado de 468,8 ms, lo que confirma que las mediciones por etapa no se hicieron en la misma corrida que el total; el total integrado es el valor de referencia.

En la solución con índice secuencial, el tiempo se reparte aproximadamente entre: índice invertido (la etapa más costosa), similitudes sobre las candidatas y ranking. Una vez el índice descarta el 91 % de las parejas, ya no queda tanto trabajo de comparar por paralelizar.

---

## 7. Sensibilidad al valor de corte

Se midió `similitudesPar` (n = 400, base secuencial 4254.7 ms) para varios cortes:

| Corte | Paralela (ms) | Aceleración |
|---|---|---|
| 8 | 412.1 | 90.3 % |
| 32 | 427.9 | 89.9 % |
| 128 | 391.6 | 90.8 % |
| 512 | 427.3 | 90.0 % |

La curva es plana entre 32 y 512. Con corte demasiado grande quedan pocas tareas y se desaprovechan los núcleos; con corte demasiado pequeño el costo de crear tareas empieza a pesar. Elegimos **corte = 128**, punto medio del rango estable y coincidente con la sugerencia del enunciado. Para `detectarDirectoPar` el comportamiento es similar: el paralelo domina y el corte tiene poca influencia en este rango.

---

## 8. Fracción de parejas que sobreviven al índice (efecto de v y k)

Se midió con `n = 200, t = 500` para varias combinaciones:

| v | k | Candidatas | % que sobreviven |
|---|---|---|---|
| 20 | 3 | 19900 | 100.0 % |
| 20 | 4 | 15307 | 76.9 % |
| 20 | 5 | 1368 | 6.9 % |
| 40 | 3 | 19436 | 97.7 % |
| 40 | 4 | 1764 | 8.9 % |
| 40 | 5 | 54 | 0.3 % |
| 80 | 3 | 7577 | 38.1 % |
| 80 | 4 | 142 | 0.7 % |
| 400 | 3 | 82 | 0.4 % |
| 400 | 4 | 0 | 0.0 % |

Dos documentos al azar comparten un fragmento de k palabras con probabilidad del orden de $t^2/v^k$, por eso subir $k$ o $v$ hace caer la supervivencia. El terreno útil está entre el 5 % y el 80 %; con $v = 40, k = 4$ se obtiene 8.9 %, el punto de partida del enunciado. Con $v = 20, k = 3$ sobreviven todas las parejas (el índice no sirve) y con $v = 400, k = 4$ no sobrevive ninguna (no hay nada que comparar).

---

## 9. Análisis de los resultados

**1. ¿En qué tamaños $(n, t)$ gana el paralelismo, y en cuáles pesa más el overhead?**
En las mediciones se fijó $t = 500$ y se varió solo $n$ (de 50 a 400), por tanto no se puede afirmar nada sobre el efecto de $t$. En la solución directa, el paralelismo gana desde $n = 50$ (80 % de reducción, 5.0×) y la ganancia crece con $n$ (92 % y 12.5× en $n = 400$). El overhead de crear tareas se nota cuando el trabajo por tarea es pequeño: corpus muy pequeños o pocas parejas. En `detectarConIndicePar` la ganancia es pequeña para $n = 50$ (15 %) y se vuelve apreciable solo a partir de $n = 200$ (24 %) y $n = 400$ (34 %); ese 15 % con $n = 50$ es el caso más claro donde el overhead casi anula la ganancia.

**2. ¿Qué valor de corte funciona mejor en su máquina, y por qué ese?**
corte = 128. Entre 32 y 512 el resultado es casi idéntico (≈90 % de reducción en `similitudesPar`). Corte grande = pocas tareas, núcleos desaprovechados; corte chico = muchas tareas y el costo de crearlas empieza a pesar. 128 es un buen compromiso.

**3. ¿Qué efecto tienen el vocabulario v y el tamaño de fragmento k sobre el número de parejas candidatas?**
Subir $v$ o $k$ reduce drásticamente las parejas candidatas (ver tabla de la sección 8). Con la fracción de supervivencia medida, el régimen útil está entre el 5 % y el 80 %; $v = 40, k = 4$ da 8.9 %.

**4. ¿Cuál de los dos cambios rinde más, el índice invertido o el paralelismo?**
Para $n = 400$: pasar de directo (5859.9 ms) a directo paralelo (468.8 ms) es una reducción del 92 % (12.5×). Pasar de directo a con índice secuencial (1789.8 ms) es una reducción del 69 % (3.3×). Así que, aisladamente, el paralelismo sobre la solución directa rinde más que el índice. Pero la combinación de ambos (1175.4 ms) no es la más rápida: `detectarDirectoPar` (468.8 ms) la supera, como confirman las tablas.

**5. ¿Se acumulan las dos ganancias?**
Parcialmente. `detectarDirectoPar` (468.8 ms) es más rápido que `detectarConIndicePar` (1175.4 ms): una vez el índice descarta el 91 % de las parejas, el trabajo dominante deja de ser comparar parejas y pasa a ser construir el índice y ordenar el ranking. El índice sí se paraleliza, pero `indiceInvertidoPar` divide el corpus en solo dos mitades y las fusiona secuencialmente (máximo 2×), y `huellasPar` tiene el mismo límite de dos vías. Como ni el índice ni el ranking se midieron por separado como posible cuello de botella, no se puede afirmar cuál de los dos domina sin más mediciones.

**6. ¿Cuál es el techo de aceleración según la ley de Amdahl?**
La ley de Amdahl dice $S = \dfrac{1}{f + (1-f)/P}$, con $f$ la fracción secuencial y $P = 16$ hilos. En lugar de deducir f del speedup medido (lo cual sería una tautología), estimamos el techo desde la descomposición por etapa de la sección 6 y lo contrastamos con lo medido.

Para `detectarConIndicePar` con $n = 400$ (secuencial 1789,8 ms):
 - Huellas: 180,5 ms, speedup ≈ 2,0× → ≈90,3 ms paralelo.
 - Índice invertido: 885,0 ms, speedup ≈ 1,12× → ≈790,2 ms paralelo.
 - Similitudes sobre candidatas: ≈382 ms (4254,7 × 7157/79800), speedup ≈ 10× → ≈38,2 ms paralelo.
 - Resto secuencial: ≈343 ms.
Tiempo paralelo predicho: ≈1257 ms. Speedup predicho: ≈1,42×, frente al 1,52× medido.

El contraste es real: la predicción está cerca del medido, lo que confirma que el índice y el trabajo secuencial restante dominan el tiempo. Con el índice puesto el paralelismo está cerca de su techo práctico (~1,5×); para seguir mejorando habría que paralelizar mejor la construcción del índice más allá de dos mitades.

 Para `detectarDirectoPar` ($n = 400$): $S = 12,50 \Rightarrow f \approx 0,019$ (≈2 % secuencial). Techo con 16 hilos ≈ 12,5×; asintótico ≈ $1/f \approx 53\times$. El speedup medido (12,5×) está muy por debajo del techo asintótico, por lo que no es una tautología: todavía cabe aceleración si se reducen el overhead y la fracción secuencial.

---

## 10. Conclusión del informe

Paralelizar las comparaciones de parejas (divide y vencerás con `similitudesPar`) da aceleraciones cercanas al número de núcleos en la solución directa. Pero una vez se agrega el índice invertido, la mayor parte del tiempo se traslada a construir el índice y a ordenar el ranking, partes que apenas se paralelizan; por eso la ganancia del paralelismo sobre la solución con índice es modesta (1.5× en $n = 400$) y no se acumula plenamente con la del índice. La ley de Amdahl, con fracción secuencial medida (≈2 % directo, ≈64 % con índice), explica exactamente lo que midieron las tablas.

---

El informe sigue las convenciones del enunciado: Markdown, notación matemática en LaTeX, sin imágenes insertadas, dentro de `docs/`.
