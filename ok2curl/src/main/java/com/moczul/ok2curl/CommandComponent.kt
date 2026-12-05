package com.moczul.ok2curl

sealed class CommandComponent {

    data object Curl : CommandComponent()
    data object Flags : CommandComponent()
    data object Method : CommandComponent()
    data object Header : CommandComponent()
    data object Body : CommandComponent()
    data object Url : CommandComponent()

    companion object {
        @JvmField
        val DEFAULT = listOf(Curl, Flags, Method, Header, Body, Url)
    }
}