package com.example.privacygalleryscanner.navigation

object Routes {
    const val Permission = "permission"
    const val Home = "home"
    const val ReviewArgument = "riskImageId"
    const val Review = "review/{$ReviewArgument}"

    fun review(riskImageId: Long): String = "review/$riskImageId"
}
