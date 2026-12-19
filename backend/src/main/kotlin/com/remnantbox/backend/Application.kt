package com.remnantbox.backend
import com.remnantbox.backend.auth.RegisterRequest
import com.remnantbox.backend.auth.RegistrationResult
import com.remnantbox.backend.auth.RegistrationService
import com.remnantbox.backend.db.DatabaseFactory
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
	data class RegisterResponse(
		val message: String,
		val userId: String? = null
	)

fun main() {
DatabaseFactory.init()

embeddedServer(
Netty,
host = "0.0.0.0",
port = 8080
) {

install(ContentNegotiation) {
	json()
}

configureRouting()
}.start(wait = true)
}

fun Application.configureRouting() {
routing {
get("/") {
call.respondText("Welcome to Remnant Box Backend!")
}

get("/health") {
call.respondText("Remnant Box API is running!")
}

get("/health/database") {
val result = DatabaseFactory.dataSource.connection.use { connection ->

connection.createStatement().use { statement -> 

statement.executeQuery("SELECT 1").use { query ->

query.next()
query.getInt(1)
}
}
}

	call.respondText(
		if (result == 1) {
		"Remnant Box database connection is working!"
		} else { "Database test failed." }
	)
	}

post("/auth/register") {
	val request = call.receive<RegisterRequest>()
	when (val result = RegistrationService.register(request))
{
	is RegistrationResult.Success -> {
		call.respond(
		HttpStatusCode.Created,
		
		RegisterResponse(
		message = "Account created successfully.",
		userId = result.userId.toString()
		)
		)
		}


	RegistrationResult.InvalidUsername -> {
		call.respond(
		HttpStatusCode.BadRequest,

		RegisterResponse("Username must contain 3-30 letters, numbers or underscore.")
		)
	}

	RegistrationResult.InvalidEmail -> {
		call.respond(
		HttpStatusCode.BadRequest,
		RegisterResponse("Please provide a valid email address.")
		)
	}

	RegistrationResult.InvalidPassword -> {
		call.respond(
		HttpStatusCode.BadRequest,
		RegisterResponse("Password must contain 8-128 characters.")
		)
	}

	RegistrationResult.AccountAlreadyExists -> {
		call.respond(
		HttpStatusCode.Conflict,
		RegisterResponse("Username or email is already registered.")
		)
	}
}
}
}
}
