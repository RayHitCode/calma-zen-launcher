package com.zen.calma.domain

import java.time.LocalDate

/**
 * Repertorio de 64 frases diarias de mentalidad ganadora, disciplina serena y esfuerzo total.
 */
object WinnerQuotes {

  val ALL: List<String> = listOf(
    "Eres un ganador: hoy haz exactamente lo que tienes que hacer.",
    "El esfuerzo total de hoy construye la vida que otros solo imaginan.",
    "No negocies con tus excusas. Cumple contigo primero.",
    "Ganar se decide en silencio, haciendo el trabajo difícil cada día.",
    "Pon todo tu esfuerzo en lo importante hoy; la disciplina nunca te falla.",
    "No cambies lo que más quieres en la vida por una distracción de cinco minutos.",
    "Los ganadores no esperan ganas: actúan y las ganas aparecen después.",
    "Tu único rival eres tú ayer. Supérate hoy con hechos, no con promesas.",
    "Cada repetición, cada página y cada vaso de agua te acercan a la cima.",
    "Haz lo difícil hoy para vivir con orgullo mañana.",
    "La calma más profunda nace de saber que diste el cien por ciento.",
    "Cuando el cuerpo duda, la disciplina manda. Sigue adelante.",
    "Eres capaz de mucho más de lo que crees: demuéstratelo hoy.",
    "Un día más de constancia te separa por kilómetros de quien se rindió.",
    "Entrena tu mente para terminar lo que empiezas, siempre.",
    "No viniste a conformarte; viniste a construir tu mejor versión.",
    "La excelencia es un hábito diario, nunca un golpe de suerte.",
    "Hoy elige el esfuerzo que te hace fuerte, no la comodidad que te debilita.",
    "Pequeñas victorias diarias crean resultados imparables.",
    "Un ganador cumple su palabra consigo mismo incluso cuando nadie mira.",
    "Cada hora enfocada vale más que diez horas distraídas.",
    "Tu futuro depende de lo que hagas hoy, no de lo que planees mañana.",
    "Respira hondo, elimina el ruido y ejecuta con determinación total.",
    "Lo que hoy cuesta esfuerzo, mañana será tu mayor ventaja.",
    "No te detengas cuando estés cansado; detente cuando hayas cumplido.",
    "La constancia silenciosa vence siempre al talento sin disciplina.",
    "Haz de hoy un día del que puedas sentirte profundamente orgulloso.",
    "Quien domina su atención, domina su destino.",
    "Cada ficha de dominó que derribas hoy multiplica tu impulso mañana.",
    "El camino a la meta exige foco absoluto. Tú tienes lo necesario.",
    "No dejes para después el paso que hoy te convierte en ganador.",
    "Cuidar tu cuerpo, tu mente y tu estudio es respetar tu propósito.",
    "Donde pones tu esfuerzo diario, ahí florece tu grandeza.",
    "Hoy no hay excusas: cuerpo fuerte, mente clara, acción enfocada.",
    "Los resultados extraordinarios pertenecen a quienes no abandonan.",
    "Trabaja en calma, avanza sin pausa y deja que tus hechos hablen.",
    "Cada vez que vences una distracción, tu carácter se hace invencible.",
    "Tú decides quién eres con cada decisión pequeña de este día.",
    "Si sabes lo que tienes que hacer, hazlo ahora y hazlo con todo.",
    "El verdadero ganador ama el proceso diario tanto como la victoria.",
    "Mantén la mirada en lo único que importa y avanza con firmeza.",
    "La fuerza se forja cumpliendo incluso en los días grises.",
    "Hoy suma un ladrillo sólido a la vida que estás construyendo.",
    "Nada detiene a alguien que se presenta todos los días sin fallar.",
    "Menos ruido, más acción; menos dudas, más entrega.",
    "Tu disciplina diaria es la prueba real de cuánto deseas llegar.",
    "Avanza paso a paso, pero con el compromiso absoluto de llegar arriba.",
    "Eres un ganador en construcción: hoy toca darlo todo otra vez.",
    "No busques atajos; la satisfacción real está en conquistar el esfuerzo.",
    "Cuanto más enfoque pones en lo esencial, más rápido llegas.",
    "La mente serena y la voluntad firme son tu superpoder.",
    "Hoy cumple tus hábitos, derriba tu dominó y duerme en paz.",
    "Cada sesión de gym y cada bloque de estudio te transforman de verdad.",
    "No permitas que el impulso de un segundo robe el trabajo de semanas.",
    "El respeto propio se gana cumpliendo lo que te prometiste al despertar.",
    "Da hoy el esfuerzo que tu yo del futuro te va a agradecer siempre.",
    "Las metas grandes se conquistan ganando el día de hoy.",
    "Sé implacable con tus distracciones y constante con tus sueños.",
    "Una decisión valiente cada mañana cambia el rumbo entero de tu año.",
    "Sigue empujando: estás mucho más cerca de lo que imaginas.",
    "La disciplina diaria convierte lo imposible en inevitable.",
    "Hoy da el máximo en lo que te da sentido; el resto sobra.",
    "Confía en tu trabajo diario: quien nunca se rinde siempre llega.",
    "Haz hoy lo que otros evitan y mañana vivirás como otros sueñan."
  )

  fun quoteForDay(date: LocalDate, manualOffset: Int = 0): String {
    val dayIndex = (date.year * 366 + date.dayOfYear + manualOffset)
    val safeIndex = ((dayIndex % ALL.size) + ALL.size) % ALL.size
    return ALL[safeIndex]
  }
}
