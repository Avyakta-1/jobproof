package com.jobproof.app.data

object BuiltInTemplates {
  val all: List<JobTemplate> = listOf(
    JobTemplate(
      id = "tpl_cleaning",
      name = "Cleaning Turnover",
      subtitle = "Homes, Airbnbs & end-of-lease cleans",
      iconName = "cleaning",
      rooms = listOf("Kitchen", "Living Room", "Bedroom", "Bathroom", "Entry & Floors"),
      isBuiltIn = true
    ),
    JobTemplate(
      id = "tpl_move_io",
      name = "Move-In / Move-Out",
      subtitle = "Security deposit & rental condition log",
      iconName = "home",
      rooms = listOf("Entryway", "Kitchen", "Living Area", "Bedroom 1", "Bathroom", "Walls & Floors"),
      isBuiltIn = true
    ),
    JobTemplate(
      id = "tpl_handyman",
      name = "Repair & Handyman",
      subtitle = "Before & after proof for client sign-off",
      iconName = "repair",
      rooms = listOf("Work Area", "Before Work", "Completed Fix", "Materials Used"),
      isBuiltIn = true
    ),
    JobTemplate(
      id = "tpl_auto",
      name = "Auto Detailing",
      subtitle = "Interior, paint & wheel restoration proof",
      iconName = "car",
      rooms = listOf("Exterior", "Wheels & Tires", "Interior Seats", "Dashboard", "Trunk"),
      isBuiltIn = true
    ),
    JobTemplate(
      id = "tpl_exterior",
      name = "Exterior & Garden",
      subtitle = "Pressure washing, roofs & yard cleanups",
      iconName = "leaf",
      rooms = listOf("Driveway", "Patio / Deck", "Front Yard", "Back Yard", "Gutters / Roof"),
      isBuiltIn = true
    ),
    JobTemplate(
      id = "tpl_general",
      name = "Quick Job",
      subtitle = "Simple flexible list with zero clutter",
      iconName = "camera",
      rooms = listOf("General"),
      isBuiltIn = true
    )
  )
}
