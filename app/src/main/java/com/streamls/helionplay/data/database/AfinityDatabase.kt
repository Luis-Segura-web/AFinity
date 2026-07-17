package com.streamls.helionplay.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.streamls.helionplay.data.database.dao.AbsDownloadDao
import com.streamls.helionplay.data.database.dao.AudibleRatingDao
import com.streamls.helionplay.data.database.dao.AudiobookshelfDao
import com.streamls.helionplay.data.database.dao.BoxSetCacheDao
import com.streamls.helionplay.data.database.dao.EpisodeDao
import com.streamls.helionplay.data.database.dao.GenreCacheDao
import com.streamls.helionplay.data.database.dao.HomeCacheDao
import com.streamls.helionplay.data.database.dao.ItemMetadataCacheDao
import com.streamls.helionplay.data.database.dao.IptvAccountDao
import com.streamls.helionplay.data.database.dao.IptvCatalogDao
import com.streamls.helionplay.data.database.dao.IptvProfileDao
import com.streamls.helionplay.data.database.dao.IptvProfileLibraryDao
import com.streamls.helionplay.data.database.dao.IptvParentalControlDao
import com.streamls.helionplay.data.database.dao.IptvDownloadDao
import com.streamls.helionplay.data.database.dao.IptvEpgDao
import com.streamls.helionplay.data.database.dao.JellyfinStatsDao
import com.streamls.helionplay.data.database.dao.JellyseerrDao
import com.streamls.helionplay.data.database.dao.LibraryCacheDao
import com.streamls.helionplay.data.database.dao.MediaStreamDao
import com.streamls.helionplay.data.database.dao.MovieDao
import com.streamls.helionplay.data.database.dao.MovieSectionDao
import com.streamls.helionplay.data.database.dao.MusicAlbumDao
import com.streamls.helionplay.data.database.dao.MusicLyricsDao
import com.streamls.helionplay.data.database.dao.MusicQueueDao
import com.streamls.helionplay.data.database.dao.MusicTrackDao
import com.streamls.helionplay.data.database.dao.PersonSectionDao
import com.streamls.helionplay.data.database.dao.SeasonDao
import com.streamls.helionplay.data.database.dao.ServerAddressDao
import com.streamls.helionplay.data.database.dao.ServerDao
import com.streamls.helionplay.data.database.dao.ServerDatabaseDao
import com.streamls.helionplay.data.database.dao.ShowDao
import com.streamls.helionplay.data.database.dao.SourceDao
import com.streamls.helionplay.data.database.dao.StudioCacheDao
import com.streamls.helionplay.data.database.dao.TopPeopleDao
import com.streamls.helionplay.data.database.dao.UserDao
import com.streamls.helionplay.data.database.dao.UserDataDao
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.database.entities.AbsDownloadEntity
import com.streamls.helionplay.data.database.entities.AfinityEpisodeDto
import com.streamls.helionplay.data.database.entities.AfinityMediaStreamDto
import com.streamls.helionplay.data.database.entities.AfinityMovieDto
import com.streamls.helionplay.data.database.entities.AfinitySeasonDto
import com.streamls.helionplay.data.database.entities.AfinitySegmentDto
import com.streamls.helionplay.data.database.entities.AfinityShowDto
import com.streamls.helionplay.data.database.entities.AfinitySourceDto
import com.streamls.helionplay.data.database.entities.AfinityTrickplayInfoDto
import com.streamls.helionplay.data.database.entities.AudibleRatingEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfAddressEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfConfigEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfEpisodeEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfItemEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfLibraryEntity
import com.streamls.helionplay.data.database.entities.AudiobookshelfProgressEntity
import com.streamls.helionplay.data.database.entities.BoxSetCacheEntity
import com.streamls.helionplay.data.database.entities.BoxSetCacheMetadata
import com.streamls.helionplay.data.database.entities.DownloadDto
import com.streamls.helionplay.data.database.entities.GenreCacheEntity
import com.streamls.helionplay.data.database.entities.GenreMovieCacheEntity
import com.streamls.helionplay.data.database.entities.GenreShowCacheEntity
import com.streamls.helionplay.data.database.entities.HomeCacheEntity
import com.streamls.helionplay.data.database.entities.ItemMetadataCacheEntity
import com.streamls.helionplay.data.database.entities.JellyfinStatsCacheEntity
import com.streamls.helionplay.data.database.entities.JellyseerrAddressEntity
import com.streamls.helionplay.data.database.entities.JellyseerrConfigEntity
import com.streamls.helionplay.data.database.entities.JellyseerrDiscoverFilterEntity
import com.streamls.helionplay.data.database.entities.JellyseerrRequestEntity
import com.streamls.helionplay.data.database.entities.LibraryCacheEntity
import com.streamls.helionplay.data.database.entities.MovieSectionCacheEntity
import com.streamls.helionplay.data.database.entities.MusicAlbumEntity
import com.streamls.helionplay.data.database.entities.MusicLyricsEntity
import com.streamls.helionplay.data.database.entities.MusicQueueEntity
import com.streamls.helionplay.data.database.entities.MusicTrackEntity
import com.streamls.helionplay.data.database.entities.PersonSectionCacheEntity
import com.streamls.helionplay.data.database.entities.ShowGenreCacheEntity
import com.streamls.helionplay.data.database.entities.StudioCacheEntity
import com.streamls.helionplay.data.database.entities.TopPeopleCacheEntity
import com.streamls.helionplay.data.models.iptv.IptvAccount
import com.streamls.helionplay.data.models.iptv.IptvCatalogItem
import com.streamls.helionplay.data.models.iptv.IptvCatalogItemCategory
import com.streamls.helionplay.data.models.iptv.IptvCatalogCategory
import com.streamls.helionplay.data.models.iptv.IptvAccountAddress
import com.streamls.helionplay.data.models.iptv.IptvProfile
import com.streamls.helionplay.data.models.iptv.IptvParentalCategory
import com.streamls.helionplay.data.models.iptv.IptvParentalSchedule
import com.streamls.helionplay.data.models.iptv.IptvParentalSettings
import com.streamls.helionplay.data.models.iptv.IptvDownload
import com.streamls.helionplay.data.models.iptv.IptvEpgProgram
import com.streamls.helionplay.data.models.iptv.IptvProfileItem
import com.streamls.helionplay.data.models.iptv.IptvCustomList
import com.streamls.helionplay.data.models.iptv.IptvCustomListItem
import com.streamls.helionplay.data.models.server.Server
import com.streamls.helionplay.data.models.server.ServerAddress
import com.streamls.helionplay.data.models.server.XtreamServer
import com.streamls.helionplay.data.models.user.AfinityUserDataDto
import com.streamls.helionplay.data.models.user.User

@Database(
    entities =
        [
            Server::class,
            ServerAddress::class,
            User::class,
            LibraryCacheEntity::class,
            BoxSetCacheEntity::class,
            BoxSetCacheMetadata::class,
            GenreCacheEntity::class,
            GenreMovieCacheEntity::class,
            ShowGenreCacheEntity::class,
            GenreShowCacheEntity::class,
            StudioCacheEntity::class,
            TopPeopleCacheEntity::class,
            PersonSectionCacheEntity::class,
            MovieSectionCacheEntity::class,
            AfinityMovieDto::class,
            AfinityShowDto::class,
            AfinitySeasonDto::class,
            AfinityEpisodeDto::class,
            AfinitySourceDto::class,
            AfinityMediaStreamDto::class,
            AfinityTrickplayInfoDto::class,
            AfinitySegmentDto::class,
            AfinityUserDataDto::class,
            DownloadDto::class,
            JellyseerrRequestEntity::class,
            JellyseerrConfigEntity::class,
            AudiobookshelfConfigEntity::class,
            AudiobookshelfLibraryEntity::class,
            AudiobookshelfItemEntity::class,
            AudiobookshelfEpisodeEntity::class,
            AudiobookshelfProgressEntity::class,
            ItemMetadataCacheEntity::class,
            JellyseerrAddressEntity::class,
            AudiobookshelfAddressEntity::class,
            JellyfinStatsCacheEntity::class,
            AbsDownloadEntity::class,
            AudibleRatingEntity::class,
            MusicQueueEntity::class,
            MusicTrackEntity::class,
            MusicAlbumEntity::class,
            MusicLyricsEntity::class,
            HomeCacheEntity::class,
            JellyseerrDiscoverFilterEntity::class,
            XtreamServer::class,
            IptvAccount::class,
            IptvCatalogItem::class,
            IptvCatalogItemCategory::class,
            IptvCatalogCategory::class,
            IptvAccountAddress::class,
            IptvProfile::class,
            IptvProfileItem::class,
            IptvCustomList::class,
            IptvCustomListItem::class,
            IptvParentalSettings::class,
            IptvParentalCategory::class,
            IptvParentalSchedule::class,
            IptvDownload::class,
            IptvEpgProgram::class,
        ],
    version = 71,
    exportSchema = false,
)
@TypeConverters(AfinityTypeConverters::class)
abstract class AfinityDatabase : RoomDatabase() {

    abstract fun serverDao(): ServerDao

    abstract fun serverAddressDao(): ServerAddressDao

    abstract fun userDao(): UserDao

    abstract fun movieDao(): MovieDao

    abstract fun showDao(): ShowDao

    abstract fun seasonDao(): SeasonDao

    abstract fun episodeDao(): EpisodeDao

    abstract fun sourceDao(): SourceDao

    abstract fun mediaStreamDao(): MediaStreamDao

    abstract fun userDataDao(): UserDataDao

    abstract fun serverDatabaseDao(): ServerDatabaseDao

    abstract fun libraryCacheDao(): LibraryCacheDao

    abstract fun boxSetCacheDao(): BoxSetCacheDao

    abstract fun genreCacheDao(): GenreCacheDao

    abstract fun studioCacheDao(): StudioCacheDao

    abstract fun topPeopleDao(): TopPeopleDao

    abstract fun personSectionDao(): PersonSectionDao

    abstract fun movieSectionDao(): MovieSectionDao

    abstract fun jellyseerrDao(): JellyseerrDao

    abstract fun audiobookshelfDao(): AudiobookshelfDao

    abstract fun itemMetadataCacheDao(): ItemMetadataCacheDao

    abstract fun jellyfinStatsDao(): JellyfinStatsDao

    abstract fun absDownloadDao(): AbsDownloadDao

    abstract fun audibleRatingDao(): AudibleRatingDao

    abstract fun musicQueueDao(): MusicQueueDao

    abstract fun musicTrackDao(): MusicTrackDao

    abstract fun musicAlbumDao(): MusicAlbumDao

    abstract fun musicLyricsDao(): MusicLyricsDao

    abstract fun homeCacheDao(): HomeCacheDao

    abstract fun xtreamServerDao(): XtreamServerDao

    abstract fun iptvAccountDao(): IptvAccountDao

    abstract fun iptvCatalogDao(): IptvCatalogDao

    abstract fun iptvProfileDao(): IptvProfileDao

    abstract fun iptvProfileLibraryDao(): IptvProfileLibraryDao

    abstract fun iptvParentalControlDao(): IptvParentalControlDao

    abstract fun iptvDownloadDao(): IptvDownloadDao

    abstract fun iptvEpgDao(): IptvEpgDao
}
