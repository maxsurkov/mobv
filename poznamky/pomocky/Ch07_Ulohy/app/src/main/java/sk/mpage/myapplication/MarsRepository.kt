package sk.mpage.myapplication

interface MarsRepository {
    suspend fun getProperties(): List<MarsPropertyDto>
}

class NetworkMarsRepository(
    private val marsApiService: MarsApiService
) : MarsRepository {
    override suspend fun getProperties(): List<MarsPropertyDto> = marsApiService.getProperties()
}
