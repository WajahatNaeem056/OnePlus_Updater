package com.wajahatnaeem.oneplusupdater.data

/** Where a device sits on the Oppo and Realme chips: series order, then newest number and highest model first. */
data class DeviceRank(val series: Int, val number: Int, val level: Int) : Comparable<DeviceRank> {
    override fun compareTo(other: DeviceRank): Int =
        compareValuesBy(this, other, { it.series }, { -it.number }, { it.level })

    companion object {
        /** Works from the market name, so a new model in a known series lands in the right place by itself. */
        fun of(name: String): DeviceRank {
            val n = name.substringAfter(' ').trim()
            val series = if (name.startsWith("Realme", true)) realme(n) else oppo(n)
            val number = Regex("\\d+").find(n)?.value?.toIntOrNull() ?: 0
            val level = when {
                n.contains("Ultra") -> 0
                n.contains("Pro+") || n.contains("Pro Max") -> 1
                n.contains("Pro") -> 2
                else -> 3
            }
            return DeviceRank(series, number, level)
        }

        // Find, Find N, Reno, F, K, the rest, tablets.
        private fun oppo(n: String) = when {
            n.startsWith("Pad") -> 6
            n.startsWith("Find N") -> 1
            n.startsWith("Find") -> 0
            n.startsWith("Reno") -> 2
            n.startsWith("F") -> 3
            n.startsWith("K") -> 4
            else -> 5
        }

        // GT, Neo, number series, P, the rest, tablets.
        private fun realme(n: String) = when {
            n.startsWith("Pad") -> 5
            n.startsWith("GT") -> 0
            n.startsWith("Neo") -> 1
            n.firstOrNull()?.isDigit() == true -> 2
            n.startsWith("P") -> 3
            else -> 4
        }
    }
}
