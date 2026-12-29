package com.example.birthdayreminder.data

data class Category(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF6750A4
)

object DefaultCategories {
    val all: List<Category> = listOf(
        Category(id = "cat_school", name = "School", colorHex = 0xFF1E88E5),
        Category(id = "cat_college", name = "College", colorHex = 0xFF8E24AA),
        Category(id = "cat_relatives", name = "Relatives", colorHex = 0xFFD81B60),
        Category(id = "cat_friends", name = "Friends", colorHex = 0xFF43A047),
        Category(id = "cat_family", name = "Family", colorHex = 0xFFFB8C00),
        Category(id = "cat_office", name = "Office", colorHex = 0xFF546E7A)
    )
}
