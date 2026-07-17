package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.iptv.IptvAccountAddress
import kotlin.test.Test
import kotlin.test.assertEquals

class XtreamAddressPolicyTest {
    @Test
    fun ordersEnabledAddressesByPriority() {
        val ordered = XtreamAddressPolicy.ordered(
            listOf(
                address("backup", priority = 10),
                address("primary", priority = 0),
                address("disabled", priority = -1, enabled = false),
            )
        )

        assertEquals(listOf("primary", "backup"), ordered.map { it.id })
    }

    @Test
    fun usesMostRecentlySuccessfulAddressWithinSamePriority() {
        val ordered = XtreamAddressPolicy.ordered(
            listOf(
                address("old", priority = 5, lastSuccessfulAt = 10),
                address("recent", priority = 5, lastSuccessfulAt = 20),
                address("never", priority = 5),
            )
        )

        assertEquals(listOf("recent", "old", "never"), ordered.map { it.id })
    }

    private fun address(
        id: String,
        priority: Int,
        enabled: Boolean = true,
        lastSuccessfulAt: Long? = null,
    ) = IptvAccountAddress(
        id = id,
        accountId = "account",
        url = "https://$id.example",
        normalizedUrl = "https://$id.example",
        priority = priority,
        allowInsecure = false,
        enabled = enabled,
        lastSuccessfulAt = lastSuccessfulAt,
    )
}
