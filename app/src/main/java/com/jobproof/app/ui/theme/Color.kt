package com.jobproof.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class JobProofColors(
  val isDark: Boolean,
  val background: Color,
  val surface: Color,
  val surfaceElevated: Color,
  val surfaceSubtle: Color,
  val glassFill: Color,
  val glassBorder: Color,
  val labelPrimary: Color,
  val labelSecondary: Color,
  val labelTertiary: Color,
  val separator: Color,
  val accent: Color,
  val accentSoft: Color,
  val beforeColor: Color,
  val afterColor: Color,
  val issueColor: Color,
  val detailColor: Color,
  val destructive: Color
)

val LightJobProofColors = JobProofColors(
  isDark = false,
  background = Color(0xFFF2F2F7),
  surface = Color(0xFFFFFFFF),
  surfaceElevated = Color(0xFFFFFFFF),
  surfaceSubtle = Color(0xFFE9E9EE),
  glassFill = Color(0xEAF9F9FB),
  glassBorder = Color(0x28000000),
  labelPrimary = Color(0xFF111114),
  labelSecondary = Color(0xFF63636A),
  labelTertiary = Color(0xFF98989F),
  separator = Color(0x22000000),
  accent = Color(0xFF007AFF),
  accentSoft = Color(0x18007AFF),
  beforeColor = Color(0xFFE07A00),
  afterColor = Color(0xFF1E9E49),
  issueColor = Color(0xFFD92D20),
  detailColor = Color(0xFF007AFF),
  destructive = Color(0xFFFF3B30)
)

val DarkJobProofColors = JobProofColors(
  isDark = true,
  background = Color(0xFF000000),
  surface = Color(0xFF1C1C1E),
  surfaceElevated = Color(0xFF2C2C2E),
  surfaceSubtle = Color(0xFF242426),
  glassFill = Color(0xE01C1C1E),
  glassBorder = Color(0x2EFFFFFF),
  labelPrimary = Color(0xFFF5F5F7),
  labelSecondary = Color(0xFF9A9AA1),
  labelTertiary = Color(0xFF636369),
  separator = Color(0x2EFFFFFF),
  accent = Color(0xFF0A84FF),
  accentSoft = Color(0x260A84FF),
  beforeColor = Color(0xFFFF9F0A),
  afterColor = Color(0xFF30D158),
  issueColor = Color(0xFFFF453A),
  detailColor = Color(0xFF0A84FF),
  destructive = Color(0xFFFF453A)
)
