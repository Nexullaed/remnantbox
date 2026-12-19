package com.remnantbox.backend.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource

object DatabaseFactory {
lateinit var dataSource: HikariDataSource
private set

fun init() {
val password = System.getenv("DB_PASSWORD") ?: error("DB_PASSWORD environment variable is missing")

val config = HikariConfig()
config.jdbcUrl = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:5432/remnant_box"
config.username = System.getenv("DB_USER") ?: "remnant_admin"
config.password = password
config.driverClassName = "org.postgresql.Driver"
config.maximumPoolSize = 10
config.minimumIdle = 2
config.connectionTimeout = 10000
config.validationTimeout = 5000
config.poolName = "RemnantBoxPool"

dataSource = HikariDataSource(config)
dataSource.connection.use { connection ->
check(connection.isValid(5)) { "PostgreSQL connection validation failed" }
}

println("Remnant Box PostgreSQL connection successful!")
}
}
