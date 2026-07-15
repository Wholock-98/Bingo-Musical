package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bingo_cards")
data class BingoCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cardNumber: Int,
    val songsSerialized: String, // Format: Title1|Artist1\nTitle2|Artist2...
    val markedIndicesSerialized: String, // Format: "0,2,4"
    val gridSize: Int, // 3, 4, 5
    val hasFreeSpace: Boolean
) {
    // Helper to get list of Pair(Title, Artist)
    fun getSongs(): List<Pair<String, String>> {
        if (songsSerialized.isEmpty()) return emptyList()
        return songsSerialized.split("\n").map { line ->
            val parts = line.split("|")
            val title = parts.getOrNull(0) ?: ""
            val artist = parts.getOrNull(1) ?: ""
            title to artist
        }
    }

    // Helper to get set of marked indices
    fun getMarkedIndices(): Set<Int> {
        if (markedIndicesSerialized.isEmpty()) return emptySet()
        return markedIndicesSerialized.split(",")
            .mapNotNull { it.toIntOrNull() }
            .toSet()
    }

    companion object {
        fun serializeSongs(songs: List<Pair<String, String>>): String {
            return songs.joinToString("\n") { "${it.first.replace("|", "-").replace("\n", " ")}|${it.second.replace("|", "-").replace("\n", " ")}" }
        }

        fun serializeMarkedIndices(indices: Set<Int>): String {
            return indices.joinToString(",")
        }
    }
}
