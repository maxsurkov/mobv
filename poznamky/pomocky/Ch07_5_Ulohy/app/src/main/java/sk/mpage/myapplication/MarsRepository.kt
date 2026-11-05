package sk.mpage.myapplication

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface MarsRepository {
    fun getPropertiesStream(): Flow<List<MarsPropertyDto>>
    suspend fun refreshProperties()
}

class OfflineFirstMarsRepository(
    private val marsDao: MarsDao,
    private val marsApiService: MarsApiService
) : MarsRepository {

    override fun getPropertiesStream(): Flow<List<MarsPropertyDto>> {
        return marsDao.getProperties().map { entities ->
            entities.map { entity ->
                MarsPropertyDto(
                    id = entity.id,
                    price = entity.price,
                    type = entity.type,
                    imgSrc = entity.imgSrc
                )
            }
        }
    }

    override suspend fun refreshProperties() {
        val networkData = marsApiService.getProperties()
        val entities = networkData.map { dto ->
            MarsPropertyEntity(
                id = dto.id,
                price = dto.price,
                type = dto.type,
                imgSrc = dto.imgSrc
            )
        }
        marsDao.insertAll(entities)
    }
}
