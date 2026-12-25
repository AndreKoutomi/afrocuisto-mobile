package com.afrocuisto.app.ui.navigation

import androidx.annotation.DrawableRes
import com.afrocuisto.app.R
import com.afrocuisto.app.ui.tips.TipSurface

/**
 * [tips] has no default value on purpose: a new page has to say which contextual tips go with it,
 * or that it needs none (null).
 */
sealed class Screen(val route: String, val tips: TipSurface?) {
    object Splash : Screen("splash", tips = null)
    object Home : Screen("home", tips = TipSurface.HOME)
    object Recipes : Screen("recipes", tips = TipSurface.RECIPES)
    object Favorites : Screen("favorites", tips = null)
    object Market : Screen("market", tips = TipSurface.MARKET)
    object Community : Screen("community", tips = TipSurface.COMMUNITY)
    object AiChef : Screen("ai_chef", tips = TipSurface.CHEF)
    object Profile : Screen("profile", tips = TipSurface.PROFILE)
    object AccountProfile : Screen("account_profile", tips = null)
    object Onboarding : Screen("onboarding", tips = null)
    object Login : Screen("login", tips = null)
    object Register : Screen("register", tips = null)

    object RecipeDetail : Screen("recipe_detail/{recipeId}", tips = TipSurface.RECIPE) {
        fun createRoute(recipeId: String) = "recipe_detail/$recipeId"
    }

    object CategoryRecipes : Screen("category_recipes/{category}", tips = null) {
        fun createRoute(category: String) = "category_recipes/$category"
    }

    object MealPlanner : Screen("meal_planner", tips = TipSurface.PLANNER)
    object Kids : Screen("kids", tips = TipSurface.KIDS)

    companion object {
        /** By lazy: the pages are only created once this class is. */
        val all: List<Screen> by lazy {
            listOf(
                Splash, Home, Recipes, Favorites, Market,
                Community, AiChef, Profile, AccountProfile, Onboarding,
                Login, Register, RecipeDetail, CategoryRecipes, MealPlanner,
                Kids
            )
        }

        fun tipsOf(route: String?): TipSurface? = all.firstOrNull { it.route == route }?.tips
    }
}

data class BottomNavItem(
    val route: String,
    val title: String,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val unselectedIconRes: Int
)

val bottomNavItems = listOf(
    BottomNavItem(
        route = Screen.Home.route,
        title = "Accueil",
        selectedIconRes = R.drawable.ic_solar_home_bold,
        unselectedIconRes = R.drawable.ic_solar_home_linear
    ),
    BottomNavItem(
        route = Screen.Recipes.route,
        title = "Recettes",
        selectedIconRes = R.drawable.ic_solar_recipes_bold,
        unselectedIconRes = R.drawable.ic_solar_recipes_linear
    ),
    BottomNavItem(
        route = Screen.Favorites.route,
        title = "Favoris",
        selectedIconRes = R.drawable.ic_solar_bookmark_bold,
        unselectedIconRes = R.drawable.ic_solar_bookmark_linear
    ),
    BottomNavItem(
        route = Screen.Market.route,
        title = "Marché",
        selectedIconRes = R.drawable.ic_solar_bag_bold,
        unselectedIconRes = R.drawable.ic_solar_bag_linear
    ),
    BottomNavItem(
        route = Screen.Community.route,
        title = "Communauté",
        selectedIconRes = R.drawable.ic_solar_users_bold,
        unselectedIconRes = R.drawable.ic_solar_users_linear
    )
)
