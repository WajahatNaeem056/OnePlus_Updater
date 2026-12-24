package com.wajahatnaeem.oneplusupdater.data

/** Oppo and Realme groups on the Devices tab, in display order. */
enum class DeviceTier(val title: String) { PREMIUM("Premium"), FLAGSHIP("Flagship"), MIDRANGE("Midrange"), TABLETS("Tablets") }

/** Where a device sits: its group, the series order inside the group, then newest number and highest model first. */
data class DeviceRank(val tier: DeviceTier, val series: Int, val number: Int, val level: Int) : Comparable<DeviceRank> {
    override fun compareTo(other: DeviceRank): Int =
        compareValuesBy(this, other, { it.tier }, { it.series }, { -it.number }, { it.level })

    companion object {
        /** Works from the market name, so a new model in a known series lands in the right group by itself. */
        fun of(name: String): DeviceRank {
            val n = name.substringAfter(' ').trim()
            val (tier, series) = if (name.startsWith("Realme", true)) realme(n) else oppo(n)
            val number = Regex("\\d+").find(n)?.value?.toIntOrNull() ?: 0
            val level = when {
                n.contains("Ultra") -> 0
                n.contains("Pro+") || n.contains("Pro Max") -> 1
                n.contains("Pro") -> 2
                else -> 3
            }
            return DeviceRank(tier, series, number, level)
        }

        private fun oppo(n: String) = when {
            n.startsWith("Pad") -> DeviceTier.TABLETS to 0
            n.startsWith("Find N") -> DeviceTier.PREMIUM to 0
            n.startsWith("Find") -> DeviceTier.PREMIUM to 1
            n.startsWith("Reno") -> DeviceTier.FLAGSHIP to 0
            n.startsWith("F") -> DeviceTier.MIDRANGE to 0
            n.startsWith("K") -> DeviceTier.MIDRANGE to 1
            else -> DeviceTier.MIDRANGE to 2
        }

        private fun realme(n: String) = when {
            n.startsWith("Pad") -> DeviceTier.TABLETS to 0
            n.startsWith("GT") -> DeviceTier.PREMIUM to 0
            n.startsWith("Neo") -> DeviceTier.PREMIUM to 1
            n.firstOrNull()?.isDigit() == true -> DeviceTier.FLAGSHIP to 0
            n.startsWith("P") && (n.contains("Pro") || n.contains("Ultra")) -> DeviceTier.FLAGSHIP to 1
            n.startsWith("P") -> DeviceTier.MIDRANGE to 0
            else -> DeviceTier.MIDRANGE to 1
        }
    }
}
