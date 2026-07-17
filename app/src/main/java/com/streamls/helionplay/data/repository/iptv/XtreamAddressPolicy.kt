package com.streamls.helionplay.data.repository.iptv

import com.streamls.helionplay.data.models.iptv.IptvAccountAddress

object XtreamAddressPolicy {
    fun ordered(addresses: List<IptvAccountAddress>): List<IptvAccountAddress> =
        addresses.asSequence()
            .filter(IptvAccountAddress::enabled)
            .sortedWith(
                compareBy<IptvAccountAddress> { it.priority }
                    .thenByDescending { it.lastSuccessfulAt ?: Long.MIN_VALUE }
                    .thenBy { it.normalizedUrl }
            )
            .toList()
}

sealed interface XtreamAddressResolution {
    data class Success(
        val address: IptvAccountAddress,
        val streamAddress: String = address.normalizedUrl,
        val streamPort: Int? = null,
    ) : XtreamAddressResolution
    data object MissingCredentials : XtreamAddressResolution
    data object NoEnabledAddresses : XtreamAddressResolution
    data class AllFailed(val attemptedUrls: List<String>) : XtreamAddressResolution
}
