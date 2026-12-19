package com.remnantbox.backend.security

import de.mkammerer.argon2.Argon2Factory

object PasswordHasher {

private val argon2 = Argon2Factory.create(
Argon2Factory.Argon2Types.ARGON2id
)

fun hash(password: String): String {
val passwordChars = password.toCharArray()

return try { argon2.hash(
3,
65536,
1,
passwordChars
)
} finally {
argon2.wipeArray(passwordChars)
}
}

fun verify(
password: String,
hashedPassword: String
): Boolean {
val passwordChars = password.toCharArray()

return try {
argon2.verify(
hashedPassword,
passwordChars
)
} finally {
argon2.wipeArray(passwordChars)
}
}
}
