package com.example.mimeproductivity.core.state

// The server's own explanation, already in Indonesian and written for the user.
class ServerMessageException(override val message: String) : Exception(message)
