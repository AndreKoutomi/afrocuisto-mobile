package com.afrocuisto.app.voice

import com.afrocuisto.app.voice.VoiceCommand.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandsTest {
    private fun alone(text: String, lang: String = "fr") = VoiceCommands.parseAlone(text, lang)

    @Test fun simpleCommands() {
        mapOf(
            "Suivant" to NEXT, "suivante" to NEXT, "étape suivante s'il te plaît" to NEXT, "suivant suivant" to NEXT,
            "Précédent" to PREVIOUS, "étape précédente" to PREVIOUS, "président" to PREVIOUS,
            "PAUSE" to PAUSE, "pose" to PAUSE, "mets en pause" to PAUSE, "Reprendre" to RESUME, "reprends la lecture" to RESUME,
            "arrêter" to STOP, "Arrête" to STOP, "arrêté" to STOP, "Arrêtez" to STOP, "stop" to STOP, "répète" to REPEAT
        ).forEach { (text, command) -> assertEquals(text, command, alone(text)) }
    }

    @Test fun conversationIsIgnored() {
        listOf(
            "arrête de faire ça", "tu peux me passer le sel", "on mange la semaine suivante chez Awa",
            "pose le couteau sur la table", "je vais reprendre du riz", "suivant ou précédent", "", "ok merci"
        ).forEach { assertNull(it, alone(it)) }
    }

    @Test fun otherLanguages() {
        assertEquals(NEXT, alone("next step please", "en"))
        assertEquals(NEXT, alone("suivant", "en"))
        assertEquals(NEXT, alone("étape suivante", "es"))
        assertNull(alone("next"))
    }

    @Test fun chunksKeepTheirPlaceInTheText() {
        val text = "Mélange : ajouter 2 c. à s. d'huile. Cuire 1.5 h à feu doux.\nServir chaud !"
        val chunks = SpeechText.chunks(text)
        assertEquals(
            listOf("Mélange : ajouter 2 c. à s. d'huile.", "Cuire 1.5 h à feu doux.", "Servir chaud !"),
            chunks.map { text.substring(it.range!!) }
        )
        assertEquals("Mélange : ajouter 2 cuillères à soupe d'huile.", chunks.first().speech)
        assertEquals(emptyList<SpokenChunk>(), SpeechText.chunks("  \n "))
    }

    @Test fun unitsAreReadInFull() {
        assertEquals("Cuire 20 à 25 minutes à 180 degrés", SpeechText.toSpeech("Cuire 20-25 min à 180°C"))
        assertEquals("Attendre 1 minute puis 200 grammes et 20 centilitres", SpeechText.toSpeech("Attendre 1 min puis 200g et 20 cl"))
        assertEquals("1 cuillère à café de sel", SpeechText.toSpeech("1 c. à c. de sel"))
        assertEquals("Laisser 10 minutes", SpeechText.toSpeech("Laisser 10 minutes"))
    }

    @Test fun aStepIsReadInOneGo() {
        val text = "Laver le riz. Égoutter. Faire revenir les oignons émincés dans une grande marmite. Saler."
        val passage = SpeechText.passages("Étape 1 sur 4.", text).single()
        assertEquals("Étape 1 sur 4. $text", passage.speech)
        assertEquals(listOf("Laver le riz.", "Égoutter."), passage.sentences.take(2).map { text.substring(it.range!!) })
        assertEquals("Étape 1 sur 4.", SpeechText.passages("Étape 1 sur 4.", " ").single().speech)
        assertEquals(emptyList<Passage>(), SpeechText.passages("", ""))

        val long = "Mélanger doucement la pâte avec une cuillère en bois. ".repeat(20)
        val passages = SpeechText.passages("Étape 2 sur 4.", long)
        assertTrue(passages.size > 1 && passages.all { it.speech.length < 520 })
        assertEquals(20, passages.sumOf { it.sentences.size })
    }

    @Test fun sentencesAreFoundInTheSound() {
        val passage = Passage(listOf(SpokenChunk("a".repeat(40)), SpokenChunk("b".repeat(20)), SpokenChunk("c".repeat(60))))
        // 90 frames with a comma, 10 of silence, 45, 12 of silence, 130.
        val sound = FloatArray(287) { if (it in 60..63 || it in 90..99 || it in 145..156) 10f else 2_000f }
        assertEquals(listOf(0, 99, 156), passage.sentenceStarts(sound))
        // No pause at all: still in order and inside the sound.
        val flat = passage.sentenceStarts(FloatArray(200) { 1_000f })
        assertEquals(flat.sorted(), flat)
        assertTrue(flat.last() < 200)
        assertEquals(listOf(0, 0, 0), passage.sentenceStarts(FloatArray(5)).map { it.coerceAtMost(0) })
    }

    @Test fun recognizedWordsAreAllUnderstood() {
        for (language in listOf("fr", "en", "es")) {
            VoiceCommands.recognizedWords(language).forEach { assertTrue(it, VoiceCommands.parseAlone(it, language) != null) }
        }
    }
}
