package sk.mpage.myapplication

data class User(
    val userId: Long = 0,
    val firstName: String,
    val lastName: String = ""
) {
    var isSelected: Boolean = false
}