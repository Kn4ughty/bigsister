package space.pawswap.bigsister

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform