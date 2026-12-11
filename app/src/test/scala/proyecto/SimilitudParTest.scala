package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
import SimilitudPar._

/**
 * Pruebas de contrato de la versión paralela: cada una compara contra la
 * versión secuencial, que es la condición que pide el enunciado. No se
 * modifican.
 */
@RunWith(classOf[JUnitRunner])
class SimilitudParTest extends AnyFunSuite {

  val c1: Corpus = Vector(
    ("d0", Vector("el", "gato", "duerme", "en", "el", "sofa")),
    ("d1", Vector("el", "gato", "duerme", "en", "la", "alfombra")),
    ("d2", Vector("la", "lluvia", "moja", "el", "parque")))

  val c2: Corpus = Vector(
    ("e0", Vector("la", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e1", Vector("toda", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e2", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "tareas", "independientes")),
    ("e3", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "hilos", "independientes")))

  test("huellasPar: da lo mismo que la secuencial") {
    assert(huellasPar(c1, 3) == huellas(c1, 3))
    assert(huellasPar(c2, 3) == huellas(c2, 3))
  }
  test("huellasPar: un corpus vacío da un vector vacío") {
    assert(huellasPar(Vector(), 2) == Vector())
  }

  test("huellasPar: un solo documento da su propia huella") {
    val c: Corpus = Vector(("D0", Vector("a", "b", "c")))
    assert(huellasPar(c, 2) == Vector(Set(Vector("a", "b"), Vector("b", "c"))))
    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: con cantidad impar de documentos coincide con huellas") {
    val c = corpusAlAzar(5, 20, 5)
    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: los documentos cortos dan huella vacía y se conserva el orden") {
    val c: Corpus = Vector(
      ("A", Vector("x")),
      ("B", Vector("x", "y", "z")),
      ("C", Vector()))
    val esperado: Vector[Huella] = Vector(
      Set.empty,
      Set(Vector("x", "y"), Vector("y", "z")),
      Set.empty)
    assert(huellasPar(c, 2) == esperado)
  }

  test("huellasPar: un corpus grande coincide con la versión secuencial") {
    val c = corpusAlAzar(101, 50, 10)
    val par = huellasPar(c, 3)
    assert(par.length == c.length)
    assert(par == huellas(c, 3))
  }

  test("similitudesPar: da lo mismo que la secuencial, y conserva el orden") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)
    assert(similitudesPar(hs, ps, 1) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, 100) == similitudes(hs, ps))
  }
  val f1: Fragmento = Vector("a", "b")
  val f2: Fragmento = Vector("b", "c")
  val f3: Fragmento = Vector("c", "d")
  val f4: Fragmento = Vector("x", "y")
  val hsMano: Vector[Huella] = Vector(Set(f1, f2), Set(f2, f3), Set(f4))

  test("similitudesPar: sin parejas devuelve un vector vacío con cualquier corte") {
    assert(List(1, 4, 100).forall(corte => similitudesPar(hsMano, Vector(), corte) == Vector()))
  }

  test("similitudesPar: coincide con similitudes para varios cortes") {
    val c = corpusConCopias(10, 40, 6, 3, 0.7)
    val hs = huellas(c, 2)
    val ps = parejas(c.length)
    val esperado = similitudes(hs, ps)
    assert(List(1, 2, 3, 7, 100).forall(corte => similitudesPar(hs, ps, corte) == esperado))
  }

  test("similitudesPar: un corte cero o negativo no se cuelga y da el mismo resultado") {
    val hs = huellas(corpusAlAzar(6, 30, 5), 2)
    val ps = parejas(6)
    val esperado = similitudes(hs, ps)
    assert(List(0, -1, -50).forall(corte => similitudesPar(hs, ps, corte) == esperado))
  }

  test("similitudesPar: valores calculados a mano") {
    // (0,1) comparten f2: 1 de 3 en la unión; las otras no comparten nada
    val esperado = Vector((0, 1, 1.0 / 3), (0, 2, 0.0), (1, 2, 0.0))
    assert(similitudesPar(hsMano, parejas(3), 1) == esperado)
  }

  test("similitudesPar: conserva el orden de ps aunque no esté ordenado") {
    val ps: Vector[Pareja] = Vector((1, 2), (0, 1), (0, 2))
    val resultado = similitudesPar(hsMano, ps, 1)
    assert(resultado.map(m => (m._1, m._2)) == ps)
    assert(resultado == Vector((1, 2, 0.0), (0, 1, 1.0 / 3), (0, 2, 0.0)))
  }


  test("fusionar: une los conjuntos del fragmento que está en los dos") {
    val g: Fragmento = Vector("a", "b")
    val h: Fragmento = Vector("c", "d")
    val i1: Indice = Map(g -> Set(0), h -> Set(1))
    val i2: Indice = Map(g -> Set(2))
    assert(fusionar(i1, i2) == Map(g -> Set(0, 2), h -> Set(1)))
    assert(fusionar(i1, Map()) == i1)
  }
  val idxA: Indice = Map(f1 -> Set(0, 1), f2 -> Set(0))
  val idxB: Indice = Map(f1 -> Set(2), f3 -> Set(2, 3))
  val idxC: Indice = Map(f2 -> Set(4), f4 -> Set(5))

  test("fusionar: el índice vacío es el elemento neutro") {
    assert(fusionar(Map(), idxA) == idxA)
    assert(fusionar(idxA, Map()) == idxA)
  }

  test("fusionar: con fragmentos distintos junta las entradas sin tocarlas") {
    val i1: Indice = Map(f1 -> Set(0))
    val i2: Indice = Map(f2 -> Set(1))
    assert(fusionar(i1, i2) == Map(f1 -> Set(0), f2 -> Set(1)))
  }

  test("fusionar: si un fragmento está en los dos, une los conjuntos de documentos") {
    val esperado: Indice = Map(f1 -> Set(0, 1, 2), f2 -> Set(0), f3 -> Set(2, 3))
    assert(fusionar(idxA, idxB) == esperado)
  }

  test("fusionar: no importa el orden de los dos índices") {
    assert(fusionar(idxA, idxB) == fusionar(idxB, idxA))
  }

  test("fusionar: es idempotente y asociativa") {
    assert(fusionar(idxA, idxA) == idxA)
    assert(fusionar(fusionar(idxA, idxB), idxC) == fusionar(idxA, fusionar(idxB, idxC)))
  }

  test("indiceInvertidoPar: da lo mismo que la secuencial en los ejemplos") {
    assert(indiceInvertidoPar(huellas(c1, 3)) == indiceInvertido(huellas(c1, 3)))
    assert(indiceInvertidoPar(huellas(c2, 3)) == indiceInvertido(huellas(c2, 3)))
  }

  test("indiceInvertidoPar: cada fragmento apunta a los documentos que lo tienen") {
    val hs: Vector[Huella] = Vector(Set(f1, f2), Set(f2, f3), Set(f4))
    val esperado: Indice = Map(f1 -> Set(0), f2 -> Set(0, 1), f3 -> Set(1),
      f4 -> Set(2))
    assert(indiceInvertidoPar(hs) == esperado)
  }

  test("indiceInvertidoPar: desplaza las posiciones de la mitad derecha") {
    // Dos huellas disjuntas: la mitad derecha va a parar al índice en 1, no en 0
    val hs: Vector[Huella] = Vector(Set(f1), Set(f2))
    assert(indiceInvertidoPar(hs) == Map(f1 -> Set(0), f2 -> Set(1)))
  }

  test("indiceInvertidoPar: un fragmento presente en las dos mitades une los conjuntos") {
    val hs: Vector[Huella] = Vector(Set(f1), Set(f2), Set(f1, f2), Set(f1))
    val esperado: Indice = Map(f1 -> Set(0, 2, 3), f2 -> Set(1, 2))
    assert(indiceInvertidoPar(hs) == esperado)
  }

  test("indiceInvertidoPar: con cero, una o dos huellas coincide con la secuencial") {
    val casos: Vector[Vector[Huella]] = Vector(
      Vector(),
      Vector(Set(f1, f2)),
      Vector(Set(f1, f2), Set(f3)))
    assert(casos.forall(hs => indiceInvertidoPar(hs) == indiceInvertido(hs)))
  }

  test("indiceInvertidoPar: con huellas vacías y corpus grandes coincide con la secuencial") {
    val conVacias: Vector[Huella] = Vector(Set.empty, Set(f1), Set.empty, Set(f2))
    assert(indiceInvertidoPar(conVacias) == indiceInvertido(conVacias))
    val c = corpusConCopias(10, 40, 6, 3, 0.7)
    val hs = huellas(c, 2)
    assert(indiceInvertidoPar(hs) == indiceInvertido(hs))
    val grande = huellas(corpusAlAzar(101, 50, 10), 3)
    assert(indiceInvertidoPar(grande) == indiceInvertido(grande))
  }

  test("detectar: las cuatro versiones coinciden") {
    val directo = detectarDirecto(c2, 3, 0.3, 5)
    assert(detectarConIndice(c2, 3, 0.3, 5) == directo)
    assert(detectarDirectoPar(c2, 3, 0.3, 5, 2) == directo)
    assert(detectarConIndicePar(c2, 3, 0.3, 5, 2) == directo)
  }

  // Casos propios de detectarDirectoPar.

  test("detectarDirectoPar propio: coincide con la secuencial en corpus vacio") {
    val c: Corpus = Vector()
    assert(detectarDirectoPar(c, 2, 0.1, 5, 1) == detectarDirecto(c, 2, 0.1, 5))
  }

  test("detectarDirectoPar propio: un solo documento no produce parejas") {
    val c: Corpus = Vector(("a", Vector("x", "y", "z", "w")))
    assert(detectarDirectoPar(c, 2, 0.0, 5, 1) == detectarDirecto(c, 2, 0.0, 5))
  }

  test("detectarDirectoPar propio: documentos identicos dan similitud 1") {
    val c: Corpus = Vector(("a", Vector("m", "n", "o")), ("b", Vector("m", "n", "o")))
    assert(detectarDirectoPar(c, 2, 0.5, 5, 1) == detectarDirecto(c, 2, 0.5, 5))
  }

  test("detectarDirectoPar propio: corte grande y corte pequeno dan el mismo resultado") {
    val r1 = detectarDirectoPar(c2, 3, 0.1, 10, 1)
    val r2 = detectarDirectoPar(c2, 3, 0.1, 10, 100)
    assert(r1 == detectarDirecto(c2, 3, 0.1, 10))
    assert(r2 == detectarDirecto(c2, 3, 0.1, 10))
  }

  test("detectarDirectoPar propio: respeta umbral y limite p") {
    val c: Corpus = Vector(
      ("a", Vector("p", "q", "r", "s")),
      ("b", Vector("p", "q", "r", "t")),
      ("c", Vector("p", "q", "u", "v")),
      ("d", Vector("x", "y", "z", "w")))
    val r = detectarDirectoPar(c, 2, 0.2, 2, 1)
    assert(r == detectarDirecto(c, 2, 0.2, 2))
    assert(r.length <= 2)
    assert(r.forall(m => m._3 >= 0.2))
  }
  test("detectarConIndicePar propio: corpus vacio y un solo documento dan ranking vacio") {
    val unico: Corpus = Vector(("a", Vector("x", "y", "z", "w")))
    assert(detectarConIndicePar(Vector(), 2, 0.1, 5, 1) == Vector())
    assert(detectarConIndicePar(unico, 2, 0.1, 5, 1) == Vector())
    assert(detectarConIndicePar(unico, 2, 0.1, 5, 1) == detectarConIndice(unico, 2, 0.1, 5))
  }

  test("detectarConIndicePar propio: ejemplos 1 y 2 del enunciado con valores a mano") {
    // Ejemplo 1: solo (0,1) es candidata, J = 2/6
    assert(detectarConIndicePar(c1, 3, 0.2, 5, 1) == Vector((0, 1, 2.0 / 6)))
    // Ejemplo 2: J(0,1) = 6/8 y J(2,3) = 4/8, en ese orden
    assert(detectarConIndicePar(c2, 3, 0.3, 5, 2) == Vector((0, 1, 0.75), (2, 3, 0.5)))
  }

  test("detectarConIndicePar propio: documentos identicos dan similitud 1 y los disjuntos no aparecen") {
    val c: Corpus = Vector(
      ("a", Vector("m", "n", "o", "p")),
      ("b", Vector("m", "n", "o", "p")),
      ("c", Vector("x", "y", "z", "w")))
    val r = detectarConIndicePar(c, 2, 0.5, 5, 1)
    assert(r == Vector((0, 1, 1.0)))
    assert(r == detectarConIndice(c, 2, 0.5, 5))
  }

  test("detectarConIndicePar propio: respeta el umbral y el tope p") {
    // J(a,b) = 2/4 = 0.5; J(a,c) = J(b,c) = 1/5 = 0.2; d no comparte nada
    val c: Corpus = Vector(
      ("a", Vector("p", "q", "r", "s")),
      ("b", Vector("p", "q", "r", "t")),
      ("c", Vector("p", "q", "u", "v")),
      ("d", Vector("x", "y", "z", "w")))
    assert(detectarConIndicePar(c, 2, 0.2, 1, 1) == Vector((0, 1, 0.5)))
    assert(detectarConIndicePar(c, 2, 0.6, 5, 1) == Vector())
    assert(detectarConIndicePar(c, 2, 0.3, 5, 1) == detectarDirecto(c, 2, 0.3, 5))
  }

  test("detectarConIndicePar propio: la copia parcial queda de primera y todos los cortes coinciden") {
    // El documento 8 copia el 80 % inicial del 0: J ronda 0,65 y el resto de
    // parejas casi no comparte fragmentos con v = 200 y k = 3
    val c = corpusConCopias(8, 60, 200, 1, 0.8)
    val esperado = detectarConIndice(c, 3, 0.3, 5)
    val r = detectarConIndicePar(c, 3, 0.3, 5, 4)
    assert(r.nonEmpty)
    assert((r.head._1, r.head._2) == (0, 8))
    assert(r == esperado)
    assert(esperado == detectarDirecto(c, 3, 0.3, 5))
    assert(List(-1, 0, 1, 7, 1000).forall(corte => detectarConIndicePar(c, 3, 0.3, 5, corte) == esperado))
  }
}

