package com.afrocuisto.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Page skeletons, each one shaped after the real page so the hand-off to the real content is a
// soft fade rather than a jump. Insets: tab pages and push pages already get status-bar padding
// from NavGraph; full-bleed pages (recipe detail, AI chef) handle their own.

private val Pill = RoundedCornerShape(50)
private val PageH = 16.dp

// ----------------------------------------------------------------------------- shared pieces

@Composable
private fun SkeletonTopBar(
    back: Boolean,
    titleWidth: Dp,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PageH)
            .padding(top = 14.dp, bottom = 10.dp)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (back) {
            BoneCircle(28.dp)
            Spacer(Modifier.width(14.dp))
        }
        Bone(width = titleWidth, height = 24.dp)
        Spacer(Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

@Composable
private fun SkeletonChips(widths: List<Dp>, height: Dp = 36.dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = PageH, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        widths.forEach { Bone(width = it, height = height, shape = Pill) }
    }
}

@Composable
private fun SkeletonSectionLabel(width: Dp = 120.dp, top: Dp = 18.dp) {
    Bone(
        modifier = Modifier.padding(start = PageH + 4.dp, top = top, bottom = 10.dp),
        width = width,
        height = 12.dp
    )
}

@Composable
private fun SkeletonRecipeCard(modifier: Modifier = Modifier) {
    SkeletonCard(modifier = modifier, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.padding(8.dp)) {
            Bone(modifier = Modifier.fillMaxWidth(), height = 120.dp, shape = RoundedCornerShape(16.dp))
            Spacer(Modifier.height(12.dp))
            Bone(modifier = Modifier.fillMaxWidth(0.55f), height = 16.dp)
            Spacer(Modifier.height(9.dp))
            Bone(modifier = Modifier.fillMaxWidth(), height = 10.dp)
            Spacer(Modifier.height(6.dp))
            Bone(modifier = Modifier.fillMaxWidth(0.8f), height = 10.dp)
            Spacer(Modifier.height(12.dp))
            Bone(modifier = Modifier.fillMaxWidth(0.7f), height = 10.dp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Bone(width = 58.dp, height = 24.dp, shape = Pill)
                Bone(width = 44.dp, height = 24.dp, shape = Pill)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SkeletonRecipeGrid(rows: Int = 3) {
    Column(
        modifier = Modifier.padding(horizontal = PageH, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkeletonRecipeCard(Modifier.weight(1f))
                SkeletonRecipeCard(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SkeletonListRow(twoLines: Boolean = true, trailing: Dp = 14.dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoneCircle(36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Bone(modifier = Modifier.fillMaxWidth(0.55f), height = 14.dp)
            if (twoLines) {
                Spacer(Modifier.height(8.dp))
                Bone(modifier = Modifier.fillMaxWidth(0.35f), height = 10.dp)
            }
        }
        Bone(width = trailing, height = 14.dp, shape = RoundedCornerShape(4.dp))
    }
}

@Composable
private fun SkeletonGroupedCard(rows: Int, content: @Composable ColumnScope.() -> Unit) {
    SkeletonCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PageH),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column {
            repeat(rows) { content() }
        }
    }
}

// ----------------------------------------------------------------------------- tab pages

@Composable
fun HomeSkeleton() {
    AfroSkeletonPage {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH)
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoneCircle(44.dp)
            Spacer(Modifier.width(12.dp))
            Bone(modifier = Modifier.weight(1f), height = 44.dp, shape = Pill)
            Spacer(Modifier.width(12.dp))
            BoneCircle(40.dp)
        }
        Bone(modifier = Modifier.padding(start = PageH, top = 24.dp), width = 130.dp, height = 13.dp)
        Bone(modifier = Modifier.padding(start = PageH, top = 10.dp), width = 220.dp, height = 28.dp)
        Spacer(Modifier.height(22.dp))
        Bone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 44.dp),
            height = 430.dp,
            shape = RoundedCornerShape(36.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Bone(width = 18.dp, height = 6.dp, shape = Pill)
            repeat(4) {
                Spacer(Modifier.width(6.dp))
                Bone(width = 6.dp, height = 6.dp, shape = CircleShape)
            }
        }
        Bone(modifier = Modifier.padding(start = 24.dp, top = 26.dp), width = 250.dp, height = 22.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Bone(width = 110.dp, height = 16.dp)
            Spacer(Modifier.weight(1f))
            Bone(width = 54.dp, height = 12.dp)
        }
        Row(
            modifier = Modifier.padding(horizontal = PageH, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Bone(modifier = Modifier.weight(1f), height = 170.dp, shape = RoundedCornerShape(22.dp))
            Bone(modifier = Modifier.weight(1f), height = 170.dp, shape = RoundedCornerShape(22.dp))
        }
    }
}

@Composable
fun RecipeListSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = false, titleWidth = 200.dp) {
            BoneCircle(42.dp)
            Spacer(Modifier.width(8.dp))
            BoneCircle(42.dp)
        }
        SkeletonChips(listOf(70.dp, 88.dp, 96.dp, 92.dp))
        SkeletonRecipeGrid(rows = 3)
    }
}

@Composable
fun FavoritesSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = false, titleWidth = 150.dp) { BoneCircle(42.dp) }
        Spacer(Modifier.height(4.dp))
        SkeletonRecipeGrid(rows = 3)
    }
}

@Composable
fun MarketSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = false, titleWidth = 120.dp) {
            Bone(width = 80.dp, height = 26.dp, shape = Pill)
            Spacer(Modifier.width(10.dp))
            BoneCircle(42.dp)
            Spacer(Modifier.width(8.dp))
            BoneCircle(42.dp)
        }
        SkeletonChips(listOf(104.dp, 86.dp), height = 32.dp)
        Bone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 8.dp),
            height = 168.dp,
            shape = RoundedCornerShape(24.dp)
        )
        SkeletonChips(listOf(78.dp, 80.dp, 104.dp), height = 32.dp)
        Column(
            modifier = Modifier.padding(horizontal = PageH, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(3) {
                SkeletonCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BoneCircle(24.dp)
                            Spacer(Modifier.width(12.dp))
                            Bone(modifier = Modifier.weight(1f), height = 15.dp)
                            Spacer(Modifier.width(40.dp))
                            Bone(width = 50.dp, height = 26.dp, shape = Pill)
                        }
                        Bone(modifier = Modifier.padding(start = 36.dp, top = 10.dp), width = 190.dp, height = 10.dp)
                        Row(Modifier.padding(start = 36.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Bone(width = 90.dp, height = 26.dp, shape = Pill)
                            Spacer(Modifier.weight(1f))
                            BoneCircle(22.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommunitySkeleton() {
    AfroSkeletonPage {
        // Titre + loupe
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Bone(width = 170.dp, height = 26.dp)
            Spacer(Modifier.weight(1f))
            BoneCircle(42.dp)
        }
        // Onglets texte soulignés
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .padding(start = 22.dp, top = 12.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            listOf(74.dp, 64.dp, 72.dp, 70.dp, 80.dp).forEach { Bone(width = it, height = 14.dp) }
        }
        // Stories
        Row(
            modifier = Modifier.padding(horizontal = PageH, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(4) { Bone(width = 102.dp, height = 150.dp, shape = RoundedCornerShape(16.dp)) }
        }
        // Composeur
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoneCircle(42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Bone(width = 110.dp, height = 14.dp)
                Spacer(Modifier.height(8.dp))
                Bone(width = 170.dp, height = 12.dp)
            }
            Bone(width = 82.dp, height = 34.dp, shape = Pill)
        }
        // Publications à plat
        repeat(2) {
            Row(Modifier.padding(start = PageH, end = PageH, top = 16.dp)) {
                BoneCircle(42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Bone(width = 150.dp, height = 14.dp)
                    Spacer(Modifier.height(8.dp))
                    Bone(width = 110.dp, height = 11.dp)
                    Spacer(Modifier.height(14.dp))
                    Bone(modifier = Modifier.fillMaxWidth(), height = 12.dp)
                    Spacer(Modifier.height(7.dp))
                    Bone(modifier = Modifier.fillMaxWidth(0.7f), height = 12.dp)
                    Spacer(Modifier.height(12.dp))
                    Bone(modifier = Modifier.fillMaxWidth(), height = 300.dp, shape = RoundedCornerShape(16.dp))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        repeat(3) { Bone(width = 38.dp, height = 16.dp) }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------- push pages

@Composable
fun ProfileSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = true, titleWidth = 140.dp)
        Bone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 6.dp),
            height = 150.dp,
            shape = RoundedCornerShape(24.dp)
        )
        SkeletonSectionLabel(width = 110.dp, top = 22.dp)
        SkeletonGroupedCard(rows = 4) { SkeletonListRow(trailing = 10.dp) }
        SkeletonSectionLabel(width = 170.dp, top = 22.dp)
        SkeletonGroupedCard(rows = 2) { SkeletonListRow(trailing = 10.dp) }
    }
}

@Composable
fun AccountProfileSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = true, titleWidth = 120.dp) { Bone(width = 64.dp, height = 28.dp, shape = Pill) }
        SkeletonCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 6.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoneCircle(84.dp)
                Spacer(Modifier.height(16.dp))
                Bone(width = 150.dp, height = 20.dp)
                Spacer(Modifier.height(10.dp))
                Bone(width = 190.dp, height = 11.dp)
                Spacer(Modifier.height(14.dp))
                Bone(width = 140.dp, height = 26.dp, shape = Pill)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Bone(width = 150.dp, height = 38.dp, shape = Pill)
                    Bone(width = 92.dp, height = 38.dp, shape = Pill)
                }
            }
        }
        SkeletonSectionLabel(width = 180.dp, top = 22.dp)
        SkeletonGroupedCard(rows = 4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoneCircle(30.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Bone(width = 90.dp, height = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Bone(modifier = Modifier.fillMaxWidth(0.7f), height = 14.dp)
                }
                Bone(width = 76.dp, height = 32.dp, shape = Pill)
            }
        }
    }
}

@Composable
fun MealPlannerSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = true, titleWidth = 190.dp) { BoneCircle(40.dp) }
        SkeletonCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 6.dp),
            shape = RoundedCornerShape(26.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BoneCircle(30.dp)
                    Spacer(Modifier.weight(1f))
                    Bone(width = 130.dp, height = 18.dp)
                    Spacer(Modifier.weight(1f))
                    BoneCircle(30.dp)
                }
                Spacer(Modifier.height(18.dp))
                repeat(6) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (row == 0) 4.dp else 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        repeat(7) {
                            Box(Modifier.width(34.dp), contentAlignment = Alignment.Center) {
                                if (row == 0) Bone(width = 24.dp, height = 10.dp)
                                else BoneCircle(24.dp)
                            }
                        }
                    }
                }
            }
        }
        Bone(modifier = Modifier.padding(start = PageH + 4.dp, top = 20.dp), width = 200.dp, height = 18.dp)
        Bone(modifier = Modifier.padding(start = PageH + 4.dp, top = 8.dp), width = 140.dp, height = 10.dp)
        Bone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 16.dp),
            height = 44.dp,
            shape = Pill
        )
        SkeletonCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BoneCircle(48.dp)
                Spacer(Modifier.height(16.dp))
                Bone(width = 170.dp, height = 15.dp)
                Spacer(Modifier.height(12.dp))
                Bone(width = 240.dp, height = 10.dp)
            }
        }
    }
}

@Composable
fun CategoryRecipesSkeleton() {
    AfroSkeletonPage {
        Bone(modifier = Modifier.padding(start = PageH, top = 10.dp), width = 42.dp, height = 42.dp, shape = CircleShape)
        Row(
            Modifier.fillMaxWidth().padding(start = PageH, end = PageH, top = 18.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Bone(width = 84.dp, height = 12.dp)
                Spacer(Modifier.height(12.dp))
                Bone(width = 170.dp, height = 28.dp)
                Spacer(Modifier.height(12.dp))
                Bone(width = 200.dp, height = 12.dp)
            }
            Bone(width = 104.dp, height = 104.dp, shape = CircleShape)
        }
        SkeletonRecipeGrid(rows = 2)
    }
}

@Composable
fun KidsSkeleton() {
    AfroSkeletonPage {
        SkeletonTopBar(back = true, titleWidth = 160.dp)
        Bone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PageH, vertical = 8.dp),
            height = 140.dp,
            shape = RoundedCornerShape(26.dp)
        )
        SkeletonRecipeGrid(rows = 2)
    }
}

// ----------------------------------------------------------------------------- full-bleed pages

@Composable
fun RecipeDetailSkeleton() {
    AfroSkeletonPage {
        Box {
            Bone(modifier = Modifier.fillMaxWidth(), height = 360.dp, shape = RoundedCornerShape(0.dp))
            SkeletonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 336.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(Modifier.padding(horizontal = 22.dp, vertical = 26.dp)) {
                    Bone(width = 70.dp, height = 10.dp)
                    Spacer(Modifier.height(12.dp))
                    Bone(width = 170.dp, height = 30.dp)
                    Spacer(Modifier.height(12.dp))
                    Bone(width = 240.dp, height = 11.dp)
                    Spacer(Modifier.height(18.dp))
                    Bone(modifier = Modifier.fillMaxWidth(), height = 11.dp)
                    Spacer(Modifier.height(7.dp))
                    Bone(modifier = Modifier.fillMaxWidth(0.85f), height = 11.dp)
                    Spacer(Modifier.height(10.dp))
                    Bone(width = 120.dp, height = 11.dp)
                    Spacer(Modifier.height(22.dp))
                    Bone(modifier = Modifier.fillMaxWidth(), height = 104.dp, shape = RoundedCornerShape(24.dp))
                    Spacer(Modifier.height(16.dp))
                    Bone(modifier = Modifier.align(Alignment.CenterHorizontally), width = 250.dp, height = 30.dp, shape = Pill)
                    Spacer(Modifier.height(28.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Bone(width = 130.dp, height = 20.dp)
                        Spacer(Modifier.weight(1f))
                        Bone(width = 96.dp, height = 30.dp, shape = Pill)
                    }
                    Spacer(Modifier.height(16.dp))
                    repeat(4) {
                        Bone(modifier = Modifier.fillMaxWidth(), height = 52.dp, shape = Pill)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = PageH, vertical = 12.dp)
            ) {
                BoneCircle(44.dp)
                Spacer(Modifier.weight(1f))
                BoneCircle(44.dp)
                Spacer(Modifier.width(10.dp))
                BoneCircle(44.dp)
            }
        }
    }
}

@Composable
fun AiChefSkeleton() {
    AfroSkeletonPage(
        modifier = Modifier
            .background(magicPalette().background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        bone = magicPalette().surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoneCircle(24.dp)
            Spacer(Modifier.width(18.dp))
            Bone(width = 130.dp, height = 18.dp)
            Spacer(Modifier.weight(1f))
            BoneCircle(24.dp)
        }
        Spacer(Modifier.weight(1f))
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Bone(width = 220.dp, height = 34.dp)
            Spacer(Modifier.height(14.dp))
            Bone(width = 290.dp, height = 26.dp)
            Spacer(Modifier.height(32.dp))
            listOf(240.dp, 210.dp, 260.dp, 220.dp).forEach { width ->
                Bone(modifier = Modifier.padding(bottom = 10.dp), width = width, height = 48.dp, shape = Pill)
            }
        }
        Spacer(Modifier.weight(1f))
        Bone(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            height = 104.dp,
            shape = RoundedCornerShape(28.dp)
        )
    }
}
