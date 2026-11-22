package com.example.lockedindungeon.data.local.repositories

import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.Context
import android.util.Log
import com.example.lockedindungeon.data.model.PackageInformationDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class UsageStatsMinute(
    val packageInfo: PackageInformationDto,
    val usageMinute : Int
)

@Singleton
class AppUsageRepository @Inject constructor(
    private val appListRepository: AppListRepository,
    private val appBlockingRepository: AppBlockingRepository,
    @ApplicationContext private val appContext : Context,
    private val ioDispatcher : CoroutineDispatcher = Dispatchers.IO
) {



    private lateinit var usageStatsManager: UsageStatsManager
    private val TAG = "AppUsageRepository"
    init {
        usageStatsManager = this.appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    }

    // UsageStatsManager queries are synchronous binder calls into the usagestats system service,
    // so they always run on the io dispatcher.
    public suspend fun getUsageDurationMinutes(packageName : String) : Int =
        withContext(ioDispatcher) {
            val stats = getUsageStats()

            stats?.first { it.packageInfo.packageName == packageName }?.usageMinute ?: 0
        }

//    return package name yang sedang di foreground or null
    public suspend fun queryWindowEvent(beginTimeMillis : Long, endTimeMillis : Long) : UsageEvents? =
        withContext(ioDispatcher) {
            val query = UsageEventsQuery.Builder(beginTimeMillis, endTimeMillis).apply {
                setEventTypes(
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                )
            }.build()

            usageStatsManager.queryEvents(query)
        }


    public suspend fun getUsageStats(): List<UsageStatsMinute>? =
        withContext(ioDispatcher) {

            val startTimeMillis = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startTimeMillis,
                System.currentTimeMillis()
            )


            stats?.groupBy {
                it -> it.packageName
            }?.map {
                (packagename, usage) ->
                val packageInfo = appListRepository.queryPackageInformation(packagename)
                UsageStatsMinute(
                    packageInfo = PackageInformationDto(
                        packagename,
                        packageInfo?.displayName ?: packagename,
                        icon = packageInfo?.icon,
                        isBlocked = packageInfo?.isBlocked ?: false
                    ),
                    usageMinute = ((usage.sumOf { it -> it.totalTimeInForeground }?: 0) / 60000).toInt()
                )
            }
        }


}
