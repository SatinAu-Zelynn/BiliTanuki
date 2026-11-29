package cn.satinau.biliclient.wear.core.util

/**
 * 保留原版 BilibiliIDConverter 的 AV/BV 双向转换算法
 */
object BilibiliIdConverter {
    private const val XOR_CODE = 23442827791579L
    private const val MASK_CODE = 2251799813685247L
    private const val MAX_AID = 1L shl 51
    private const val BASE = 58L
    private const val ALPHABET = "FcwAPNKTMug3GV5Lj7EJnHpWsx4tb8haYeviqBz6rkCy12mUSDQX9RdoZf"
    private val SWAP_POS = intArrayOf(3, 9, 4, 7)

    fun aidToBvid(aid: Long): String {
        val bytes = charArrayOf('B', 'V', '1', '0', '0', '0', '0', '0', '0', '0', '0', '0')
        var bvIndex = bytes.lastIndex
        var tmp = (MAX_AID or aid) xor XOR_CODE
        while (tmp > 0L) {
            bytes[bvIndex] = ALPHABET[(tmp % BASE).toInt()]
            tmp /= BASE
            bvIndex--
        }
        bytes.swap(SWAP_POS[0], SWAP_POS[1])
        bytes.swap(SWAP_POS[2], SWAP_POS[3])
        return String(bytes)
    }

    fun bvidToAid(bvid: String): Long {
        if (bvid.length < 12) return 0L
        val chars = bvid.toCharArray()
        chars.swap(SWAP_POS[0], SWAP_POS[1])
        chars.swap(SWAP_POS[2], SWAP_POS[3])
        var tmp = 0L
        for (i in 3 until chars.size) {
            val idx = ALPHABET.indexOf(chars[i])
            if (idx < 0) return 0L
            tmp = tmp * BASE + idx
        }
        return (tmp and MASK_CODE) xor XOR_CODE
    }

    private fun CharArray.swap(i: Int, j: Int) {
        val t = this[i]
        this[i] = this[j]
        this[j] = t
    }
}
