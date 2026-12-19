package com.remnantbox.backend.auth
import com.remnantbox.backend.db.DatabaseFactory
import com.remnantbox.backend.security.PasswordHasher
import java.sql.SQLException
import java.util.UUID

sealed class RegistrationResult {
data class Success(val userId: UUID) : RegistrationResult()
data object InvalidUsername : RegistrationResult()
data object InvalidEmail : RegistrationResult()
data object InvalidPassword : RegistrationResult()
data object AccountAlreadyExists : RegistrationResult()
}

object RegistrationService {

fun register(request: RegisterRequest): RegistrationResult {
val username = request.userName.trim()
val email = request.email.trim().lowercase()
val password = request.password

//username validation

if (!username.matches(Regex("^[A-Za-z0-9_]{3,30}$"))) {
return RegistrationResult.InvalidUsername }

//email validation
if (email.length > 255 || !email.matches(Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))) 
{ return RegistrationResult.InvalidEmail }

//password validation

if (password.length < 8 || password.length > 128) {
return RegistrationResult.InvalidPassword }

val passwordHash = PasswordHasher.hash(password)

return try {
DatabaseFactory.dataSource.connection.use { connection ->

val sql = """
INSERT INTO users (user_name, email, password_hash)
VALUES (?, ?, ?)
RETURNING id 
""".trimIndent()

connection.prepareStatement(sql).use { statement ->
statement.setString(1, username)
statement.setString(2, email)
statement.setString(3, passwordHash)

statement.executeQuery().use { result ->
if (!result.next()) {
throw SQLException("Inserting user failed, NO ID returned.")
}
val id = result.getObject("id", UUID::class.java)
RegistrationResult.Success(id)
}
}
}
} catch (exception: SQLException) {
if (exception.sqlState == "23505") { 
RegistrationResult.AccountAlreadyExists
} else {
throw exception
}
}
}
}
