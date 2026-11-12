package com.techfix.app.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * FIXI brand: verified against the production landing's home.module.css,
 * apps/web-public/src/app/home.module.css at deployment commit
 * fe2f3bececa0f5b1cd901bf5a842c6e4817597ae (2026-11-12 review).
 *
 * --brand: #25D2D9, --ink: #0F172A, --muted: #475569,
 * --line: #E2E8F0; soft background: #F8FAFC; soft turquoise: #ECFCFC.
 *
 * Status hues are operational semantics, NOT additional brand identities.
 */
val PrimaryLight = Color(0xFF25D2D9)
val PrimaryContainerLight = Color(0xFFECFCFC)
val AccentLight = Color(0xFF0F172A)
val SuccessLight = Color(0xFF22C55E)
val WarningLight = Color(0xFFF59E0B)
val ErrorLight = Color(0xFFEF4444)
val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val TextPrimaryLight = Color(0xFF0F172A)
val TextSecondaryLight = Color(0xFF475569)
val BorderLight = Color(0xFFE2E8F0)

// Dark mode: keep the *same* corporate cyan, adapt its containers/neutral surfaces
// for legibility. Container/night surfaces are accessibility adaptations, not
// claims that those exact dark-mode values appear in the landing's CSS.
val PrimaryDark = Color(0xFF25D2D9)
val PrimaryContainerDark = Color(0xFF113B43)
val AccentDark = Color(0xFFCBD5E1)
val SuccessDark = Color(0xFF34D399)
val WarningDark = Color(0xFFFBBF24)
val ErrorDark = Color(0xFFF87171)
val BackgroundDark = Color(0xFF0B1220)
val SurfaceDark = Color(0xFF111B2C)
val SurfaceVariantDark = Color(0xFF1E293B)
val TextPrimaryDark = Color(0xFFF8FAFC)
val TextSecondaryDark = Color(0xFFCBD5E1)
val BorderDark = Color(0xFF334155)

// Landing CTA pairs #25D2D9 with #0F172A (dark ink on cyan).
val OnPrimaryLight = Color(0xFF0F172A)
// Brand-colored labels/icons on white use an accessible darker shade.
// The official #25D2D9 is retained for filled CTAs and active backgrounds.
val PrimaryOnSurfaceLight = Color(0xFF096A70)
val PrimaryOnSurfaceDark = Color(0xFF25D2D9)
val OnPrimaryContainerLight = Color(0xFF0F172A)
val OnAccentLight = Color(0xFFFFFFFF)

// Bright status backgrounds require dark ink for accessible labels.
val OnSuccessLight = Color(0xFF06301B)
val OnWarningLight = Color(0xFF3B2606)
val OnErrorLight = Color(0xFF3A0505)

val OnPrimaryDark = Color(0xFF0F172A)
val OnPrimaryContainerDark = Color(0xFFECFCFC)
val OnAccentDark = Color(0xFF0F172A)
val OnStatusDark = Color(0xFF0F172A)

// Status color as text/ink on a light surface (not as a fill).
val SuccessOnSurfaceLight = Color(0xFF15803D)
val WarningOnSurfaceLight = Color(0xFF92400E)
val AccentOnSurfaceLight = Color(0xFF0F172A)
