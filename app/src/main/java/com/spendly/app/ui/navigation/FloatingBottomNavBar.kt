package com.spendly.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendly.app.ui.theme.*

enum class NavDestination(val title: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    TRANSACTIONS("Transactions", Icons.Rounded.ReceiptLong),
    REPORTS("Reports", Icons.Rounded.BarChart),
    BUDGETS("Budgets", Icons.Rounded.AccountBalanceWallet),
    MORE("More", Icons.Rounded.MoreHoriz)
}

/**
 * Custom Floating Capsule Bottom Navigation Bar (Specification Section 3):
 * - Floats above gesture navigation bar with 16dp side margins and navigationBarsPadding()
 * - 72dp height, fully rounded capsule shape, dark charcoal-green container with subtle border
 * - Smooth spring-animated active pill expanding to display icon + label
 * - Inactive destinations show compact centered icon with muted color
 */
@Composable
fun FloatingBottomNavBar(
    selectedDestination: NavDestination,
    onDestinationSelected: (NavDestination) -> Unit,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(CharcoalGreen)
                .border(1.dp, BorderGreen, RoundedCornerShape(36.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NavDestination.entries.forEach { destination ->
                val isSelected = destination == selectedDestination
                val interactionSource = remember { MutableInteractionSource() }

                val itemWeight by animateFloatAsState(
                    targetValue = if (isSelected) 1.85f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navWeight"
                )

                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) ActivePillGreen else Color.Transparent,
                    animationSpec = tween(durationMillis = 220),
                    label = "pillBg"
                )

                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) SoftMintGreen else MutedGrey,
                    animationSpec = tween(durationMillis = 220),
                    label = "iconTint"
                )

                Box(
                    modifier = Modifier
                        .weight(itemWeight)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(pillColor)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onDestinationSelected(destination)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.title,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )

                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(tween(180)) + expandHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMedium)
                            ),
                            exit = fadeOut(tween(120)) + shrinkHorizontally(
                                animationSpec = spring(stiffness = Spring.StiffnessMedium)
                            )
                        ) {
                            Text(
                                text = destination.title,
                                color = SoftWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
