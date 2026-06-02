package com.example.player

import android.util.Log

data class LyricLine(
    val timeMs: Long,
    val text: String
)

object LrcParser {
    /**
     * Parses an LRC format string or plain text into a sorted list of LyricLine objects.
     */
    fun parse(lrcText: String?): List<LyricLine> {
        if (lrcText.isNullOrBlank()) return emptyList()

        val lines = lrcText.split("\n")
        val lyricLines = mutableListOf<LyricLine>()

        // Regex for time stamps: [mm:ss] or [mm:ss.SS] or [mm:ss.SSS] or [mm:ss:SS]
        val timeRegex = Regex("\\[(\\d{2}):(\\d{2})(?:[.:](\\d{2,3}))?\\]")

        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) continue

            // Find all matching time tags in a single line
            val matches = timeRegex.findAll(trimmedLine).toList()
            if (matches.isEmpty()) {
                // If it starts with [ and has a :, it is metadata like [ti:title] [ar:artist] [al:album]
                if (trimmedLine.startsWith("[") && trimmedLine.contains(":")) {
                    continue
                } else {
                    // Plain static lyric line, index at 0 or distribute
                    lyricLines.add(LyricLine(0L, trimmedLine))
                }
                continue
            }

            // Extract the lyric text (removing all time tags)
            val cleanLyric = trimmedLine.replace(timeRegex, "").trim()

            for (match in matches) {
                try {
                    val minutes = match.groupValues[1].toLong()
                    val seconds = match.groupValues[2].toLong()
                    val fractionStr = match.groupValues.getOrNull(3) ?: ""
                    
                    var milliseconds = minutes * 60 * 1000L + seconds * 1000L
                    
                    if (fractionStr.isNotEmpty()) {
                        val fraction = fractionStr.toLong()
                        milliseconds += if (fractionStr.length == 2) {
                            fraction * 10L // centiseconds (CS) -> ms
                        } else {
                            fraction // milliseconds (MS)
                        }
                    }
                    lyricLines.add(LyricLine(milliseconds, cleanLyric))
                } catch (e: Exception) {
                    Log.e("LrcParser", "Error parsing time tag in line: $trimmedLine", e)
                }
            }
        }

        // Return sorted by time, if all are 0, they retain insertion order.
        return lyricLines.sortedWith(compareBy({ it.timeMs }, { 0 }))
    }
}
