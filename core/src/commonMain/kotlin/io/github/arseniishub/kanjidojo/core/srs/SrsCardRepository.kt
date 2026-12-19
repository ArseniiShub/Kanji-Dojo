package io.github.arseniishub.kanjidojo.core.srs

import io.github.arseniishub.kanjidojo.core.user_data.database.FsrsCardRepository
import io.github.arseniishub.kanjidojo.core.user_data.database.ObservableRepository

interface SrsCardRepository : ObservableRepository {
    suspend fun get(key: SrsCardKey): SrsCard?
    suspend fun getAll(): Map<SrsCardKey, SrsCard>
    suspend fun update(key: SrsCardKey, card: SrsCard)
}

class DefaultSrsCardRepository(
    private val fsrsCardRepository: FsrsCardRepository
) : SrsCardRepository,
    ObservableRepository by fsrsCardRepository {

    override suspend fun get(key: SrsCardKey): SrsCard? {
        return fsrsCardRepository.get(key)?.let { SrsCard(it) }
    }

    override suspend fun getAll(): Map<SrsCardKey, SrsCard> {
        return fsrsCardRepository.getAll().mapValues { SrsCard(it.value) }
    }

    override suspend fun update(key: SrsCardKey, card: SrsCard) {
        fsrsCardRepository.update(key, card.fsrsCard)
    }

}