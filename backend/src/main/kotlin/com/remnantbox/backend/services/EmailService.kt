package com.remnantbox.backend.services

import jakarta.mail.Message
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import java.util.Properties

class EmailService {

    private val host = System.getenv("MAILTRAP_HOST")
        ?: error("MAILTRAP_HOST is missing")

    private val port = System.getenv("MAILTRAP_PORT")
        ?: error("MAILTRAP_PORT is missing")

    private val username = System.getenv("MAILTRAP_USERNAME")
        ?: error("MAILTRAP_USERNAME is missing")

    private val password = System.getenv("MAILTRAP_PASSWORD")
        ?: error("MAILTRAP_PASSWORD is missing")

    private val sender = System.getenv("MAILTRAP_FROM_EMAIL")
        ?: error("MAILTRAP_FROM_EMAIL is missing")

    fun sendEmail(
        recipient: String,
        subject: String,
        htmlContent: String
    ) {
        val properties = Properties().apply {
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.starttls.required", "true")
            put("mail.smtp.host", host)
            put("mail.smtp.port", port)
            put("mail.smtp.connectiontimeout", "10000")
            put("mail.smtp.timeout", "10000")
            put("mail.smtp.writetimeout", "10000")
        }

        val session = Session.getInstance(properties)

        val message = MimeMessage(session).apply {
            setFrom(sender)
            setRecipients(Message.RecipientType.TO, recipient)
            setSubject(subject, "UTF-8")
            setContent(htmlContent, "text/html; charset=UTF-8")
        }

        Transport.send(message, username, password)
    }
}

