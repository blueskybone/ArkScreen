package com.blueskybone.arkscreen.domain.repository


import com.blueskybone.arkscreen.domain.model.account.AccountEf
import com.blueskybone.arkscreen.domain.model.account.AccountSk
import com.blueskybone.arkscreen.domain.model.cache.EndfieldStaminaCache
import com.blueskybone.arkscreen.domain.model.operator.OperatorAssets
import com.blueskybone.arkscreen.domain.model.operator.endfield.EndfieldCharacterAssets
import com.blueskybone.arkscreen.domain.model.realtime.EndfieldRealtimeSnapshot
import com.blueskybone.arkscreen.domain.model.realtime.RealTimeData


/**
 * Created by blueskybone
 * Date: 2026/3/10
 */
interface SklandRepository {

    suspend fun fetchRealTimeData(account: AccountSk): Result<RealTimeData>  //解析实时数据

    suspend fun fetchCharAssets(account: AccountSk): Result<OperatorAssets>    //解析干员资产

    suspend fun fetchEndfieldCharacters(account: AccountEf): Result<EndfieldCharacterAssets>

    suspend fun fetchEndfieldRealtime(account: AccountEf): Result<EndfieldRealtimeSnapshot>

    suspend fun getEndfieldStaminaCache(account: AccountEf): EndfieldStaminaCache

    suspend fun fetchAkCheckResult(account: AccountSk): Result<String> //明日方舟签到结果

    suspend fun fetchEfCheckResult(account: AccountEf): Result<String> //终末地签到结果

    suspend fun setRealTimeCache(account: AccountSk, realTimeData: RealTimeData)

    suspend fun getRealtimeCache(account: AccountSk): com.blueskybone.arkscreen.domain.model.cache.RealtimeCacheSnapshot
}
