package com.groundcontrol.tuner.model

data class Tuning(
    val name: String,
    val codename: String,
    val description: String,
    val strings: List<String>,
    val notes: List<Note>,
)

object Tunings {
    val all: List<Tuning> = listOf(
        Tuning(
            "Standard",
            "NOMINAL",
            "Default mission configuration — E-A-D-G-B-E",
            listOf("E2", "A2", "D3", "G3", "B3", "E4"),
            listOf(
                Note("E2", 40), Note("A2", 45), Note("D3", 50),
                Note("G3", 55), Note("B3", 59), Note("E4", 64),
            ),
        ),
        Tuning(
            "Drop D",
            "DESCENT",
            "Lower the 6th string — D-A-D-G-B-E",
            listOf("D2", "A2", "D3", "G3", "B3", "E4"),
            listOf("D2", "A2", "D3", "G3", "B3", "E4").mapIndexed { _, s ->
                Note(s, when (s) { "D2" -> 38; "A2" -> 45; "D3" -> 50; "G3" -> 55; "B3" -> 59; else -> 64 })
            },
        ),
        Tuning(
            "Half Step Down",
            "TWILIGHT",
            "Slightly lower orbit — Eb-Ab-Db-Gb-Bb-Eb",
            listOf("Eb2", "Ab2", "Db3", "Gb3", "Bb3", "Eb4"),
            listOf(
                Note("Eb2", 39), Note("Ab2", 44), Note("Db3", 49),
                Note("Gb3", 54), Note("Bb3", 58), Note("Eb4", 63),
            ),
        ),
        Tuning(
            "Full Step Down",
            "DEEP SPACE",
            "Two semitones down — D-G-C-F-A-D",
            listOf("D2", "G2", "C3", "F3", "A3", "D4"),
            listOf(
                Note("D2", 38), Note("G2", 43), Note("C3", 48),
                Note("F3", 53), Note("A3", 57), Note("D4", 62),
            ),
        ),
        Tuning(
            "Drop C",
            "GRAVITY WELL",
            "Heavy drop — C-G-C-F-A-D",
            listOf("C2", "G2", "C3", "F3", "A3", "D4"),
            listOf(
                Note("C2", 36), Note("G2", 43), Note("C3", 48),
                Note("F3", 53), Note("A3", 57), Note("D4", 62),
            ),
        ),
        Tuning(
            "Open G",
            "NEBULA G",
            "Keith Richards territory — D-G-D-G-B-D",
            listOf("D2", "G2", "D3", "G3", "B3", "D4"),
            listOf(
                Note("D2", 38), Note("G2", 43), Note("D3", 50),
                Note("G3", 55), Note("B3", 59), Note("D4", 62),
            ),
        ),
        Tuning(
            "Open D",
            "SOLAR D",
            "Resonant open chord — D-A-D-F#-A-D",
            listOf("D2", "A2", "D3", "F#3", "A3", "D4"),
            listOf(
                Note("D2", 38), Note("A2", 45), Note("D3", 50),
                Note("F#3", 54), Note("A3", 57), Note("D4", 62),
            ),
        ),
        Tuning(
            "DADGAD",
            "CELTIC COMET",
            "Fingerstyle favorite — D-A-D-G-A-D",
            listOf("D2", "A2", "D3", "G3", "A3", "D4"),
            listOf(
                Note("D2", 38), Note("A2", 45), Note("D3", 50),
                Note("G3", 55), Note("A3", 57), Note("D4", 62),
            ),
        ),
        Tuning(
            "Open E",
            "SUPERNOVA E",
            "Bright open E — E-B-E-G#-B-E",
            listOf("E2", "B2", "E3", "G#3", "B3", "E4"),
            listOf(
                Note("E2", 40), Note("B2", 47), Note("E3", 52),
                Note("G#3", 56), Note("B3", 59), Note("E4", 64),
            ),
        ),
        Tuning(
            "Open C",
            "COSMIC C",
            "Lush open C major — C-G-C-G-C-E",
            listOf("C2", "G2", "C3", "G3", "C4", "E4"),
            listOf(
                Note("C2", 36), Note("G2", 43), Note("C3", 48),
                Note("G3", 55), Note("C4", 60), Note("E4", 64),
            ),
        ),
    )
}