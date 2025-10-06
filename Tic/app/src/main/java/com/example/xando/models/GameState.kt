package com.example.tictactoe

data class GameState(
    var board: List<String> = List(9) { "" }, // indexes 0..8
    var turn: String = "X",
    var playerX: String = "",
    var playerO: String = "",
    var result: String = "" // "", "X", "O", "DRAW"
)
