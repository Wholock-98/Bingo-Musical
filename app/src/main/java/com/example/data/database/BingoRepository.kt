package com.example.data.database

import kotlinx.coroutines.flow.Flow

class BingoRepository(private val bingoDao: BingoDao) {
    val allSongs: Flow<List<SongEntity>> = bingoDao.getAllSongs()
    val allCards: Flow<List<BingoCardEntity>> = bingoDao.getAllCards()

    suspend fun insertSongs(songs: List<SongEntity>) {
        bingoDao.insertSongs(songs)
    }

    suspend fun insertSong(song: SongEntity) {
        bingoDao.insertSong(song)
    }

    suspend fun updateSong(song: SongEntity) {
        bingoDao.updateSong(song)
    }

    suspend fun deleteSong(song: SongEntity) {
        bingoDao.deleteSong(song)
    }

    suspend fun clearAllSongs() {
        bingoDao.clearAllSongs()
    }

    suspend fun insertCards(cards: List<BingoCardEntity>) {
        bingoDao.insertCards(cards)
    }

    suspend fun updateCard(card: BingoCardEntity) {
        bingoDao.updateCard(card)
    }

    suspend fun clearAllCards() {
        bingoDao.clearAllCards()
    }
}
