package com.afrocuisto.app.voice

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

enum class VoiceCommand { NEXT, PREVIOUS, PAUSE, RESUME, REPEAT, STOP }

/** A sentence to read, with its place in the text shown on screen (null for announcements). */
data class SpokenChunk(val speech: String, val range: IntRange? = null)

/** Sentences read by the voice in one go. */
data class Passage(val sentences: List<SpokenChunk>) {
    val speech = sentences.joinToString(" ") { it.speech }

    /**
     * Where each sentence starts in the sound, in frames of [AudioFrames.FRAME_MS]. The voice gives no timing:
     * the place is estimated from the length of the text, then moved to the nearest pause.
     */
    fun sentenceStarts(levels: FloatArray): List<Int> {
        if (sentences.size < 2 || levels.isEmpty()) return sentences.map { 0 }
        val quiet = levels.max() * 0.06f
        val firstSound = levels.indexOfFirst { it > quiet }
        if (firstSound < 0) return sentences.map { 0 }
        val lastSound = levels.indexOfLast { it > quiet }
        val pauses = mutableListOf<IntRange>()
        var from = -1
        for (i in firstSound..lastSound) {
            if (levels[i] <= quiet) {
                if (from < 0) from = i
            } else if (from >= 0) {
                if (i - from >= 3) pauses += from until i
                from = -1
            }
        }
        val total = sentences.sumOf { it.speech.length + 6 }.toFloat()
        val starts = mutableListOf(0)
        var read = 0
        for (sentence in sentences.dropLast(1)) {
            read += sentence.speech.length + 6
            val expected = firstSound + (lastSound - firstSound) * read / total
            val reach = 10 + (lastSound - firstSound) * 0.12f
            // A long pause wins over a slightly closer comma.
            val pause = pauses.filter { it.first > starts.last() && abs(it.last - expected) <= reach }
                .minByOrNull { abs(it.last - expected) - 3f * it.count() }
            starts += (pause?.last ?: expected.toInt()).coerceIn(starts.last(), levels.lastIndex)
        }
        return starts
    }
}

/**
 * Understands the commands of the voice guide. No Android dependency: covered by unit tests.
 *
 * Said in silence, the sentence must be the command and nothing else, so a kitchen conversation triggers
 * nothing. Commands said over the reading are sorted by [CommandDetector].
 */
object VoiceCommands {

    private class Vocabulary(val exact: Map<String, VoiceCommand>, val loose: Map<String, VoiceCommand>, val fillers: Set<String>)

    private fun words(command: VoiceCommand, list: String) = list.split(' ').map { it to command }

    private val french = Vocabulary(
        exact = (
            words(VoiceCommand.NEXT, "suivant suivante") +
                words(VoiceCommand.PREVIOUS, "precedent precedente") +
                words(VoiceCommand.PAUSE, "pause") +
                words(VoiceCommand.RESUME, "reprendre reprends reprend reprenez") +
                words(VoiceCommand.REPEAT, "repete repeter repetez") +
                words(VoiceCommand.STOP, "arreter arrete arretez stop")
            ).toMap(),
        // Close words the recogniser often writes instead, accepted only when said alone.
        loose = (
            words(VoiceCommand.NEXT, "suivants suivantes suite prochain prochaine") +
                words(VoiceCommand.PREVIOUS, "precedents precedentes president retour") +
                words(VoiceCommand.PAUSE, "pauses pose poses") +
                words(VoiceCommand.RESUME, "reprise continue continuer continuez") +
                words(VoiceCommand.REPEAT, "repetes") +
                words(VoiceCommand.STOP, "arret arrets arretes stoppe")
            ).toMap(),
        fillers = "ok kokot etape etapes la le les l a s il te vous plait svp merci lecture maintenant passe va mets met en fais une".split(' ').toSet()
    )
    /** The recogniser speaks French: English words are added to the French ones, Spanish ones cannot be. */
    private val english = Vocabulary(
        exact = french.exact + (
            words(VoiceCommand.NEXT, "next") + words(VoiceCommand.PREVIOUS, "previous back") +
                words(VoiceCommand.RESUME, "resume") + words(VoiceCommand.REPEAT, "repeat")
            ),
        loose = french.loose,
        fillers = french.fillers + "step the go to please reading now".split(' ')
    )

    private fun vocabulary(language: String) = if (language == "en") english else french

    /** Words the recogniser is asked to look for, as its dictionary spells them. */
    fun recognizedWords(language: String): List<String> = listOf(
        "suivant", "suivante", "étape suivante", "précédent", "précédente", "étape précédente", "pause",
        "reprendre", "reprends", "répéter", "répète", "arrêter", "arrête", "arrêtez", "stop"
    ) + if (language == "en") listOf("next", "previous", "back", "resume", "repeat") else emptyList()

    fun exact(word: String, language: String): VoiceCommand? =
        tokenize(word).singleOrNull()?.let { vocabulary(language).exact[it] }

    /** Commands present in a text being read: « arrêter » also excludes « arrête », which sounds the same. */
    fun commandsIn(text: String, language: String): Set<VoiceCommand> =
        tokenize(text).mapNotNull { vocabulary(language).exact[it] }.toSet()

    fun tokenize(text: String): List<String> =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }

    /** Command heard in silence: the sentence holds one command, and only polite words around it. */
    fun parseAlone(heard: String, language: String): VoiceCommand? {
        val vocabulary = vocabulary(language)
        val words = tokenize(heard)
        val commands = words.mapNotNull { vocabulary.exact[it] ?: vocabulary.loose[it] }.distinct()
        val command = commands.singleOrNull() ?: return null
        val onlyCommand = words.all { it in vocabulary.exact || it in vocabulary.loose || it in vocabulary.fillers }
        return command.takeIf { onlyCommand }
    }
}

/** Prepares the text of a step for the voice. No Android dependency: covered by unit tests. */
object SpeechText {

    private val sentenceEnd = Regex("(?<=[.!?…;:])\\s+(?=[\\p{Lu}\\p{N}«\"(])|\\n+")

    fun chunks(text: String): List<SpokenChunk> {
        val result = mutableListOf<SpokenChunk>()
        var start = 0
        fun add(end: Int) {
            var from = start
            var to = end
            while (from < to && text[from].isWhitespace()) from++
            while (to > from && text[to - 1].isWhitespace()) to--
            if (from >= to) return
            val speech = toSpeech(text.substring(from, to))
            if (speech.any { it.isLetterOrDigit() }) result += SpokenChunk(speech, from until to)
        }
        sentenceEnd.findAll(text).forEach { match ->
            add(match.range.first)
            start = match.range.last + 1
        }
        add(text.length)
        return result
    }

    /**
     * What is asked to the voice in one go: a whole step, so that one voice reads it from start to end with a
     * natural flow. Only a very long step is cut. The announcement goes with the first sentence.
     */
    fun passages(intro: String, text: String): List<Passage> {
        val sentences = chunks(text).toMutableList()
        val announcement = toSpeech(intro)
        if (announcement.isNotEmpty()) {
            val first = sentences.removeFirstOrNull()
            sentences.add(0, SpokenChunk("$announcement ${first?.speech.orEmpty()}".trim(), first?.range))
        }
        val groups = mutableListOf<MutableList<SpokenChunk>>()
        for (sentence in sentences) {
            val current = groups.lastOrNull()
            if (current != null && current.sumOf { it.speech.length } + sentence.speech.length <= 500) {
                current += sentence
            } else {
                groups += mutableListOf(sentence)
            }
        }
        return groups.map(::Passage)
    }

    fun toSpeech(raw: String): String {
        var text = raw
        fun swap(pattern: String, replacement: String) {
            text = text.replace(Regex(pattern, RegexOption.IGNORE_CASE), replacement)
        }
        swap("\\bc\\.?\\s*à\\s*s(?:oupe)?\\b\\.?", "cuillères à soupe")
        swap("\\bc\\.?\\s*à\\s*(?:c(?:afé)?|t(?:hé)?)\\b\\.?", "cuillères à café")
        swap("\\b1 cuillères\\b", "1 cuillère")
        swap("(\\d)\\s*(?:-|–)\\s*(\\d)", "$1 à $2")
        swap("(\\d)\\s*°\\s*C?\\b", "$1 degrés")
        swap("(\\d)\\s*°", "$1 degrés")
        swap("\\b1\\s*min\\b\\.?", "1 minute")
        swap("(\\d)\\s*min\\b\\.?", "$1 minutes")
        swap("(\\d)\\s*sec\\b\\.?", "$1 secondes")
        swap("(\\d)\\s*kg\\b", "$1 kilos")
        swap("(\\d)\\s*g\\b", "$1 grammes")
        swap("(\\d)\\s*ml\\b", "$1 millilitres")
        swap("(\\d)\\s*cl\\b", "$1 centilitres")
        text = text.replace(Regex("[*_#•]+"), " ").replace(Regex("\\s+"), " ")
        return text.trim()
    }
}
