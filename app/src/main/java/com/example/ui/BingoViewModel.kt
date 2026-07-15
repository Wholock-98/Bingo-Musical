package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PresetSongs
import com.example.data.database.AppDatabase
import com.example.data.database.BingoCardEntity
import com.example.data.database.BingoRepository
import com.example.data.database.SongEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BingoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = BingoRepository(database.bingoDao())

    // UI state flows
    val allSongs: StateFlow<List<SongEntity>> = repository.allSongs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCards: StateFlow<List<BingoCardEntity>> = repository.allCards.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    init {
        // Auto-seed database with preset songs if empty
        viewModelScope.launch {
            val currentSongs = repository.allSongs.first()
            if (currentSongs.isEmpty()) {
                val seedData = PresetSongs.SONGS.map { (title, artist) ->
                    SongEntity(title = title, artist = artist)
                }
                repository.insertSongs(seedData)
            }
        }
    }

    // CSV or Raw Text Import
    fun importCsv(csvText: String, overwrite: Boolean) {
        viewModelScope.launch {
            if (overwrite) {
                repository.clearAllSongs()
            }
            val lines = csvText.split("\n")
            val songsToInsert = mutableListOf<SongEntity>()
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                // Support semicolon or comma separators
                val delimiter = if (trimmed.contains(";")) ";" else ","
                val parts = trimmed.split(delimiter)
                val title = parts.getOrNull(0)?.trim() ?: ""
                val artist = parts.getOrNull(1)?.trim() ?: ""
                if (title.isNotEmpty()) {
                    songsToInsert.add(SongEntity(title = title, artist = artist))
                }
            }
            if (songsToInsert.isNotEmpty()) {
                repository.insertSongs(songsToInsert)
            }
        }
    }

    // CRUD Songs
    fun addSong(title: String, artist: String) {
        viewModelScope.launch {
            repository.insertSong(SongEntity(title = title, artist = artist))
        }
    }

    fun updateSong(song: SongEntity) {
        viewModelScope.launch {
            repository.updateSong(song)
        }
    }

    fun deleteSong(song: SongEntity) {
        viewModelScope.launch {
            repository.deleteSong(song)
        }
    }

    fun toggleSongSelection(song: SongEntity) {
        viewModelScope.launch {
            repository.updateSong(song.copy(isSelected = !song.isSelected))
        }
    }

    fun setAllSongsSelected(selected: Boolean) {
        viewModelScope.launch {
            val updated = allSongs.value.map { it.copy(isSelected = selected) }
            repository.insertSongs(updated)
        }
    }

    fun selectRandomSongs(count: Int) {
        viewModelScope.launch {
            val songs = allSongs.value
            if (songs.isEmpty()) return@launch
            val selectedIds = songs.shuffled().take(count).map { it.id }.toSet()
            val updated = songs.map { song ->
                song.copy(isSelected = selectedIds.contains(song.id))
            }
            repository.insertSongs(updated)
        }
    }

    fun clearAllSongs() {
        viewModelScope.launch {
            repository.clearAllSongs()
        }
    }

    fun loadPresetSongs() {
        viewModelScope.launch {
            val seedData = PresetSongs.SONGS.map { (title, artist) ->
                SongEntity(title = title, artist = artist)
            }
            repository.insertSongs(seedData)
        }
    }

    // Cards Logic
    fun generateCards(count: Int, gridSize: Int, hasFreeSpace: Boolean) {
        viewModelScope.launch {
            _isGenerating.value = true
            _errorState.value = null
            
            // Delete old cards
            repository.clearAllCards()

            val activeSongs = allSongs.value.filter { it.isSelected }
            val slotsNeeded = if (gridSize == 5 && hasFreeSpace) {
                (gridSize * gridSize) - 1
            } else {
                gridSize * gridSize
            }

            if (activeSongs.size < slotsNeeded) {
                _errorState.value = "Se necesitan al menos $slotsNeeded canciones activas. Actualmente tienes ${activeSongs.size} seleccionadas."
                _isGenerating.value = false
                return@launch
            }

            val cardsToInsert = mutableListOf<BingoCardEntity>()
            for (i in 1..count) {
                val shuffled = activeSongs.shuffled()
                val cardSongs = mutableListOf<Pair<String, String>>()
                
                var songIndex = 0
                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        if (gridSize == 5 && hasFreeSpace && r == 2 && c == 2) {
                            cardSongs.add("ESPACIO LIBRE" to "¡Comodín!")
                        } else {
                            val song = shuffled[songIndex]
                            cardSongs.add(song.title to song.artist)
                            songIndex++
                        }
                    }
                }

                cardsToInsert.add(
                    BingoCardEntity(
                        cardNumber = i,
                        songsSerialized = BingoCardEntity.serializeSongs(cardSongs),
                        markedIndicesSerialized = "",
                        gridSize = gridSize,
                        hasFreeSpace = hasFreeSpace
                    )
                )
            }
            repository.insertCards(cardsToInsert)
            _isGenerating.value = false
        }
    }

    fun toggleCellMarked(card: BingoCardEntity, index: Int) {
        viewModelScope.launch {
            val currentMarks = card.getMarkedIndices().toMutableSet()
            if (currentMarks.contains(index)) {
                currentMarks.remove(index)
            } else {
                currentMarks.add(index)
            }
            repository.updateCard(
                card.copy(
                    markedIndicesSerialized = BingoCardEntity.serializeMarkedIndices(currentMarks)
                )
            )
        }
    }

    fun clearAllCards() {
        viewModelScope.launch {
            repository.clearAllCards()
        }
    }

    // Generate HTML for printing
    fun generatePrintHtml(): String {
        val cards = allCards.value
        if (cards.isEmpty()) return "<html><body><h2 style='text-align:center;'>No hay tarjetas de bingo generadas.</h2></body></html>"

        val sb = StringBuilder()
        sb.append("""
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>Tarjetas de Bingo Musical</title>
                <style>
                    body {
                        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                        background-color: #ffffff;
                        color: #333333;
                        margin: 0;
                        padding: 10px;
                    }
                    .card-container {
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        gap: 40px;
                        margin: 0 auto;
                        max-width: 850px;
                        width: 100%;
                    }
                    .bingo-card {
                        border: 3px solid #222222;
                        border-radius: 12px;
                        width: 100%;
                        padding: 20px;
                        box-sizing: border-box;
                        background: #ffffff;
                        page-break-inside: avoid;
                        box-shadow: 0 4px 10px rgba(0,0,0,0.05);
                        margin-bottom: 20px;
                    }
                    .card-header {
                        text-align: center;
                        margin-bottom: 15px;
                        border-bottom: 2px dashed #444444;
                        padding-bottom: 10px;
                    }
                    .card-header h2 {
                        margin: 0;
                        font-size: 24px;
                        color: #111111;
                        text-transform: uppercase;
                        letter-spacing: 1.5px;
                    }
                    .card-header p {
                        margin: 5px 0 0 0;
                        font-size: 14px;
                        color: #666666;
                        font-weight: 500;
                    }
                    .grid {
                        display: grid;
                        border: 2.5px solid #222222;
                        background-color: #222222;
                        gap: 1.5px;
                        border-radius: 4px;
                        overflow: hidden;
                    }
                    .grid-3 {
                        grid-template-columns: repeat(3, 1fr);
                    }
                    .grid-4 {
                        grid-template-columns: repeat(4, 1fr);
                    }
                    .grid-5 {
                        grid-template-columns: repeat(5, 1fr);
                    }
                    .cell {
                        background-color: #ffffff;
                        aspect-ratio: 1.5;
                        display: flex;
                        flex-direction: column;
                        justify-content: center;
                        align-items: center;
                        text-align: center;
                        padding: 6px;
                        box-sizing: border-box;
                        overflow: hidden;
                    }
                    .cell-title {
                        font-weight: 700;
                        color: #111111;
                        margin-bottom: 3px;
                        line-height: 1.2;
                        font-size: 11px;
                        word-break: break-word;
                    }
                    .cell-artist {
                        font-size: 9px;
                        color: #666666;
                        line-height: 1.1;
                        word-break: break-word;
                    }
                    .cell-free {
                        background-color: #f0fdf4;
                        font-weight: 800;
                        color: #16a34a;
                        text-transform: uppercase;
                        font-size: 12px;
                        border: 1px dashed #16a34a;
                        box-sizing: border-box;
                    }
                    .footer {
                        text-align: center;
                        font-size: 11px;
                        color: #888888;
                        margin-top: 15px;
                        font-style: italic;
                    }
                    @media print {
                        @page {
                            size: landscape;
                            margin: 5mm;
                        }
                        body {
                            padding: 0;
                        }
                        .bingo-card {
                            box-shadow: none;
                            border: 3px solid #000000;
                            page-break-after: always;
                            margin-bottom: 0;
                            height: 94vh;
                            display: flex;
                            flex-direction: column;
                            justify-content: space-between;
                        }
                        .grid {
                            border: 2.5px solid #000000;
                            background-color: #000000;
                        }
                        .cell {
                            background-color: #ffffff;
                        }
                    }
                </style>
            </head>
            <body>
                <div class="card-container">
        """.trimIndent())

        for (card in cards) {
            val sizeClass = "grid-${card.gridSize}"
            sb.append("""
                <div class="bingo-card">
                    <div class="card-header">
                        <h2>Bingo Musical</h2>
                        <p>Tarjeta #${card.cardNumber} &bull; Matriz ${card.gridSize}x${card.gridSize}</p>
                    </div>
                    <div class="grid $sizeClass">
            """.trimIndent())

            val songs = card.getSongs()
            for (idx in songs.indices) {
                val song = songs[idx]
                val isFreeSpace = card.gridSize == 5 && card.hasFreeSpace && idx == 12
                
                if (isFreeSpace) {
                    sb.append("""
                        <div class="cell cell-free">
                            <div class="cell-title">ESPACIO</div>
                            <div class="cell-artist">LIBRE</div>
                        </div>
                    """.trimIndent())
                } else {
                    sb.append("""
                        <div class="cell">
                            <div class="cell-title">${escapeHtml(song.first)}</div>
                            <div class="cell-artist">${escapeHtml(song.second)}</div>
                        </div>
                    """.trimIndent())
                }
            }

            sb.append("""
                    </div>
                    <div class="footer">
                        Tacha la canción cuando suene. ¡Consigue línea o BINGO!
                    </div>
                </div>
            """.trimIndent())
        }

        sb.append("""
                </div>
            </body>
            </html>
        """.trimIndent())

        return sb.toString()
    }

    private fun escapeHtml(str: String): String {
        return str.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
