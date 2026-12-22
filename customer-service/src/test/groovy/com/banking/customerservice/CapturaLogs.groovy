package com.banking.customerservice

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.slf4j.LoggerFactory

/** Captura los logs de una clase para verificar nivel, texto y que no se filtren datos personales. */
class CapturaLogs implements AutoCloseable {

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>()
    private final Logger logger
    private final Level nivelAnterior

    CapturaLogs(Class clase) {
        logger = (Logger) LoggerFactory.getLogger(clase)
        nivelAnterior = logger.level
        logger.level = Level.INFO
        appender.start()
        logger.addAppender(appender)
    }

    List<ILoggingEvent> getEventos() { appender.list }

    List<String> mensajes(Level nivel) { appender.list.findAll { it.level == nivel }*.formattedMessage }

    @Override
    void close() {
        logger.detachAppender(appender)
        logger.level = nivelAnterior
    }
}
